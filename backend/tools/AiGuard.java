import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * AiGuard —— 跨平台（Windows/Linux 通用）的提交前守卫，纯 JDK 运行，不需要 bash / node / 外部工具。
 *
 * 用法（Windows 与 Linux 相同，均在 backend 目录下）：
 *   编译：javac -d "target/tools-classes" "tools/AiGuard.java"
 *   运行：java -cp "target/tools-classes" AiGuard [--owner=student] [--base=origin/main]
 *
 * 退出码：0 通过；1 有 FAIL（CI / 合并据此拒绝）。
 * 检查项（与 AGENTS.md 一致）：
 *   1). 禁区文件是否被改动（只允许 init 负责人）
 *   2). 二进制/数据/本地配置文件不得进入版本库
 *   3). 单文件 >5MB 失败，>1MB 警告
 *   4). Java 中不得出现建表/改表 SQL
 *   5). 模块越界（--owner 指定自己负责的模块）
 *   6). 改动文件的提交信息格式（最近一条 HEAD 标题）
 */
public final class AiGuard {

    private static final Set<String> PROTECTED = Set.of(
            "backend/pom.xml",
            "backend/src/main/resources/application.yml",
            "backend/src/main/resources/application-dev.yml",
            "backend/src/main/resources/application-prod.yml",
            "backend/src/main/resources/schema.sql",
            "backend/src/main/resources/data.sql",
            "backend/src/main/java/edu/student/common/Result.java",
            "backend/src/main/java/edu/student/common/GlobalExceptionHandler.java",
            "backend/tools/AiGuard.java",
            "AGENTS.md",
            "CLAUDE.md");

    private static final Pattern BINARY = Pattern.compile("(?i).*\\.(mv\\.db|trace\\.db|lock\\.db|jar|class|zip|rar|7z|exe|dll|so)$");
    private static final Pattern SQL_IN_JAVA = Pattern.compile("(?i)\\b(create|drop|alter)\\s+table\\b");
    private static final Pattern COMMIT_MSG = Pattern.compile(
            "^(feat|fix|refactor|test|docs|style|chore|build|ci)(\\([a-z]+\\))?: .{1,50}$");

    private static int failures = 0;
    private static int warnings = 0;
    private static final List<String> failMsgs = new ArrayList<>();
    private static final List<String> warnMsgs = new ArrayList<>();

    public static void main(String[] argv) {
        String owner = arg(argv, "--owner=");
        String base = arg(argv, "--base=");
        if (base == null || base.isBlank()) {
            base = "origin/main";
        }
        System.out.println("AiGuard 运行：base=" + base + "，owner=" + (owner == null ? "(未指定，跳过模块越界检查)" : owner));

        List<String> files = changedFiles(base);
        if (files.isEmpty()) {
            System.out.println("[OK] 没有需要检查的改动。");
            System.exit(0);
        }
        System.out.println("待检查文件 " + files.size() + " 个。");

        for (String f : files) {
            checkProtected(f);
            checkBinary(f);
            checkSize(f);
            checkJavaSql(f);
            checkModuleScope(f, owner);
        }
        checkCommitMessage();

        System.out.println();
        for (String m : failMsgs) System.out.println("[FAIL] " + m);
        for (String m : warnMsgs) System.out.println("[WARN] " + m);
        if (failures > 0) {
            System.out.println();
            System.out.println("========== 未通过（" + failures + " 项） ==========");
            System.out.println("请按上面 [FAIL] 修复后再提交，规则见 AGENTS.md。不明白就找 init 负责人，不要自己猜。");
            System.exit(1);
        }
        System.out.println("========== AiGuard 通过（警告 " + warnings + "） ==========");
        System.exit(0);
    }

    // ---------------- 检查项 ----------------

    private static void checkProtected(String f) {
        if (PROTECTED.contains(f)) {
            fail("禁区文件被修改：" + f + "（只能由 init 负责人改，见 AGENTS.md 责任人表）");
        }
    }

    private static void checkBinary(String f) {
        if (BINARY.matcher(f).matches()) {
            fail("禁止提交二进制/数据文件：" + f);
        }
        if (f.startsWith("backend/db/") || f.equals(".env") || f.equals(".env.local")
                || f.endsWith("application-local.yml")) {
            fail("禁止提交本地数据或本地配置：" + f + "（是不是忘了 .gitignore）");
        }
    }

    private static void checkSize(String f) {
        File file = new File(f);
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
        try {
            String text = Files.readString(Path.of(f), StandardCharsets.UTF_8);
            Matcher m = SQL_IN_JAVA.matcher(text);
            if (m.find()) {
                fail("Java 中出现建表/改表 SQL：" + f + "（表结构统一由 init 的 schema.sql 负责）");
            }
        } catch (IOException e) {
            warn("无法读取 " + f + "：" + e.getMessage());
        }
    }

    private static void checkModuleScope(String f, String owner) {
        if (owner == null || owner.isBlank()) return;
        String mod = moduleOf(f);
        if (mod != null && !mod.equals(owner)) {
            fail("越界：" + f + " 属于 " + mod + " 模块，而你只负责 " + owner);
        }
    }

    private static String moduleOf(String f) {
        String[] mods = {"student", "course", "enrollment", "system"};
        for (String m : mods) {
            if (f.startsWith("backend/src/main/java/edu/student/" + m + "/")
                    || f.startsWith("backend/src/main/resources/templates/" + m + "/")) {
                return m;
            }
        }
        return null;
    }

    private static void checkCommitMessage() {
        String msg = git("log -1 --format=%s");
        if (msg == null || msg.isBlank()) {
            warn("无提交信息（首次提交时正常）");
            return;
        }
        if (msg.startsWith("Merge ") || msg.startsWith("Revert ")) return;
        if (!COMMIT_MSG.matcher(msg).matches()) {
            fail("提交信息格式不对：\"" + msg + "\"；应为 <type>(<scope>): <subject>，详见 docs/commit规范.md");
        }
    }

    // ---------------- 工具 ----------------

    /** 取改动文件：优先 base...HEAD，无 base 时退回暂存区。 */
    private static List<String> changedFiles(String base) {
        List<String> out = new ArrayList<>();
        String list = git("diff --name-only --diff-filter=ACMR " + base + "...HEAD");
        if (list == null || list.isBlank()) {
            list = git("diff --cached --name-only --diff-filter=ACMR");
        }
        if (list == null) return out;
        for (String line : list.split("\\R")) {
            if (!line.isBlank()) out.add(line.trim());
        }
        return out;
    }

    private static String git(String args) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    System.getProperty("os.name").toLowerCase().contains("win") ? "git.exe" : "git");
            pb.command().addAll(List.of(args.split(" ")));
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