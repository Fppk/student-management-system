import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AiGuard —— 跨平台（Windows/Linux/macOS 通用）的提交前守卫，纯 JDK 运行。
 *
 * 用法（Windows 与 Linux/macOS 相同，均在 backend 目录下）：
 *   编译：javac -d "target/tools-classes" "tools/AiGuard.java"
 *   运行：java -cp "target/tools-classes" AiGuard [--base=origin/main]
 *   由 Maven 自动调用：mvnw(.cmd) -B -ntp validate
 */
public final class AiGuard {

    /** 公共契约文件：改动不拦，但提示 [WARN] 提醒同组同学注意。 */
    private static final Set<String> CONTRACT_FILES = Set.of(
            "backend/pom.xml",
            "backend/src/main/resources/application.yml",
            "backend/src/main/resources/application-dev.yml",
            "backend/src/main/resources/application-prod.yml",
            "backend/src/main/resources/schema.sql",
            "backend/src/main/resources/data.sql",
            "backend/src/main/java/edu/student/common/Result.java",
            "backend/src/main/java/edu/student/common/GlobalExceptionHandler.java",
            "backend/src/main/java/edu/student/common/BizException.java",
            "backend/tools/AiGuard.java",
            "commitlint.config.cjs",
            "AGENTS.md",
            "CLAUDE.md");

    private static final Pattern BINARY =
            Pattern.compile("(?i).*\\.(mv\\.db|trace\\.db|lock\\.db|jar|class|zip|rar|7z|exe|dll|so|dylib)$");
    private static final Pattern SQL_IN_JAVA = Pattern.compile("(?i)\\b(create|drop|alter)\\s+table\\b");
    private static final Pattern COMMIT_MSG = Pattern.compile(
            "^(feat|fix|refactor|test|docs|style|chore|build|ci|init)(\\([a-z]+\\))?: .{1,60}$");

    private static int failures = 0;
    private static int warnings = 0;
    private static final List<String> failMsgs = new ArrayList<>();
    private static final List<String> warnMsgs = new ArrayList<>();
    private static Path repoRoot;

    public static void main(String[] argv) {
        String base = arg(argv, "--base=");
        if (base == null || base.isBlank()) {
            base = "origin/main";
        }
        String top = git("rev-parse", "--show-toplevel");
        repoRoot = (top != null && !top.isBlank()) ? Path.of(top) : Path.of("..").toAbsolutePath().normalize();

        System.out.println("AiGuard 运行：base=" + base + ", root=" + repoRoot);

        List<String> files = changedFiles(base);
        if (files.isEmpty()) {
            System.out.println("[OK] 没有需要检查的改动。");
            System.exit(0);
        }
        System.out.println("待检查文件 " + files.size() + " 个。");

        for (String f : files) {
            checkBinary(f);
            checkSize(f);
            checkJavaSql(f);
            noteContract(f);
        }
        checkCommitMessages(base);

        System.out.println();
        for (String m : failMsgs) System.out.println("[FAIL] " + m);
        for (String m : warnMsgs) System.out.println("[WARN] " + m);
        if (failures > 0) {
            System.out.println();
            System.out.println("========== 未通过（" + failures + " 项） ==========");
            System.out.println("请按上面 [FAIL] 修复后再提交。规则见 AGENTS.md。");
            System.exit(1);
        }
        System.out.println("========== AiGuard 通过（警告 " + warnings + "） ==========");
        System.exit(0);
    }

    // ---------------- 检查项 ----------------

    private static void checkBinary(String f) {
        if (BINARY.matcher(f).matches()) {
            fail("禁止提交二进制/数据文件：" + f);
        }
        if (f.startsWith("backend/db/") || f.startsWith("db/") || f.equals(".env") || f.equals(".env.local")
                || f.endsWith("application-local.yml") || f.endsWith(".log")) {
            fail("禁止提交本地数据、日志或本地配置：" + f + "（请检查 .gitignore）");
        }
    }

    private static void checkSize(String f) {
        File file = repoRoot.resolve(f).toFile();
        if (!file.isFile()) return;
        long size = file.length();
        if (size > 5L * 1024 * 1024) {
            fail("文件过大（>5MB）：" + f);
        } else if (size > 1024L * 1024) {
            warn("文件偏大（>1MB）：" + f);
        }
    }

    private static void checkJavaSql(String f) {
        if (!f.endsWith(".java")) return;
        Path path = repoRoot.resolve(f);
        if (!Files.isRegularFile(path)) return;
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            Matcher m = SQL_IN_JAVA.matcher(text);
            if (m.find()) {
                fail("Java 中出现建表/改表 SQL：" + f + "（表结构只能写在 schema.sql）");
            }
        } catch (IOException e) {
            warn("无法读取 " + f + "：" + e.getMessage());
        }
    }

    /** 契约文件只提示，不拦：让所有人从 CI 结果里看到“有人动了共同前提”。 */
    private static void noteContract(String f) {
        if (CONTRACT_FILES.contains(f)) {
            warn("改动了公共契约文件：" + f + "（不拦，但请在 PR 描述里说明原因）");
        }
        if (f.startsWith(".github/")) {
            warn("改动了 CI/合并配置：" + f + "（会影响所有人的合并流程，请在 PR 描述里说明）");
        }
    }

    private static void checkCommitMessages(String base) {
        String logs = git("log", base + "..HEAD", "--format=%s");
        if (logs == null || logs.isBlank()) {
            String single = git("log", "-1", "--format=%s");
            if (single == null || single.isBlank()) {
                warn("无提交信息（首次提交时正常）");
                return;
            }
            logs = single;
        }
        for (String msg : logs.split("\\R")) {
            if (msg.isBlank() || msg.startsWith("Merge ") || msg.startsWith("Revert ")) {
                continue;
            }
            if (!COMMIT_MSG.matcher(msg.trim()).matches()) {
                fail("提交信息格式不对：\"" + msg + "\"；应为 <type>(<scope>): <subject>，详见 docs/commit规范.md");
            }
        }
    }

    // ---------------- 工具 ----------------

    /** 取改动文件：优先 base...HEAD，无 diff 时退回暂存区。 */
    private static List<String> changedFiles(String base) {
        List<String> out = new ArrayList<>();
        String list = git("diff", "--name-only", "--diff-filter=ACMR", base + "...HEAD");
        if (list == null || list.isBlank()) {
            list = git("diff", "--cached", "--name-only", "--diff-filter=ACMR");
        }
        if (list == null) return out;
        for (String line : list.split("\\R")) {
            if (!line.isBlank()) out.add(line.trim());
        }
        return out;
    }

    private static String git(String... args) {
        try {
            List<String> cmd = new ArrayList<>();
            cmd.add(System.getProperty("os.name").toLowerCase().contains("win") ? "git.exe" : "git");
            cmd.addAll(List.of(args));
            ProcessBuilder pb = new ProcessBuilder(cmd);
            if (repoRoot != null) {
                pb.directory(repoRoot.toFile());
            }
            pb.redirectErrorStream(false);
            Process p = pb.start();
            String s;
            try (var in = p.getInputStream()) {
                s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            int code = p.waitFor();
            return code == 0 ? s.trim() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String arg(String[] a, String prefix) {
        for (String s : a) if (s.startsWith(prefix)) return s.substring(prefix.length());
        return null;
    }

    private static void fail(String m) { failures++; failMsgs.add(m); }
    private static void warn(String m) { warnings++; warnMsgs.add(m); }

    private AiGuard() {
    }
}
