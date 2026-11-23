# 学生管理系统（本科大作业）

> Purpose: 五人大作业。Spring Boot 3.2 + H2 文件库 + MyBatis-Plus + Thymeleaf 的课程大作业，覆盖《企业级架构开发技术》前四章的技能点（入门/配置/持久层/Web）。
>
> **开工三连：`git pull --rebase` → 读完本文件 → 只改你负责的目录。本文件没写的规则 = 不许自己决定。**

## Getting started
- Start here: `backend/`（工程本体）、`docs/`（契约与流程）
- Main steps: `git clone` → `cd backend` → `./mvnw spring-boot:run`（Windows 用 `mvnw.cmd`）→ 打开 http://localhost:8080
- Result: 启动后访问 `/init/status` 看到「数据库 / 表 / 种子」全部 OK，即为基线可用。

## 责任人与目录所有权

| 目录/文件 | 负责人 | 其他人 |
| --- | --- | --- |
| `backend/pom.xml`、`backend/src/main/resources/application*.yml`、`backend/tools/AiGuard.java`、`.github/**`、`docs/**`、`AGENTS.md`、`CLAUDE.md`、`commitlint.config.cjs` | **init 负责人（你）** | **只读，禁止修改** |
| `backend/src/main/java/common/**`（`Result`、全局异常） | **init 负责人（你）** | 只读 |
| `backend/src/main/java/init/**` | **init 负责人（你）** | 只读 |
| `backend/src/main/java/student/**`、`templates/student/**` | 成员 B | 只读 |
| `backend/src/main/java/course/**`、`templates/course/**` | 成员 C | 只读 |
| `backend/src/main/java/enrollment/**`、`templates/enrollment/**` | 成员 D | 只读 |
| `backend/src/main/java/system/**`（登录/角色）、`templates/system/**` | 成员 E | 只读 |

需要新依赖 → **改 `pom.xml` 只能由 init 负责人做**；需要新接口 → 先改 `docs/02-接口契约.md`（走 PR）。

## 技术定案（不许自己改）

- Java **17**，Spring Boot **3.2.0**，MyBatis-Plus **spring-boot3-starter 3.5.18**，H2 **2.2.224**（固定版本，禁止 `latest`），Thymeleaf。
- 数据源：**H2 文件库** `backend/db/students`（`MODE=MySQL`），**不引入 MySQL、Druid、JPA**。
- 时间：`LocalDateTime`，统一 `UTC+8` 显示；主键：`@TableId(type = IdType.AUTO)`。
- 响应包装：一律使用 `common/Result<T>`；异常交给 `common/GlobalExceptionHandler`。

## 提交前（所有 AI 必须执行，否则 CI 拒绝合并）

**Windows 与 Linux 相同一条命令（在仓库根目录下执行，`backend\mvnw.cmd` 会自动换成 `.cmd`）：**

```bat
cd backend
mvnw.cmd -B -ntp validate -Downer=<你的模块>   :: Windows
./mvnw   -B -ntp validate -Downer=<你的模块>   # Linux（你）
```

- `<你的模块>` 取 `student` / `course` / `enrollment` / `system`（init 负责人用 `-Downer=init` 或省略）；
- 这条命令会依次执行 **AiGuard（Java 校验器：禁区/二进制/越界/SQL/提交信息）**，失败会在控制台用中文告诉你改哪里；
- 编译检查用 `mvnw.cmd -B -ntp -DskipTests compile`（同样 Windows 原生）。
- **全程不依赖 bash / node / 任何 `.sh` 脚本。**

## Change rules
- May change: 你负责目录内的代码与模板；`docs/members/<你>.md` 里记录学习过程。
- Do not change: 上表「只读」的文件；`backend/db/`（H2 二进制库，已在 gitignore）；`backend/target/`。
- Commit 格式见 `docs/commit规范.md`；合并走 `docs/零审查流程.md`（CI 全绿自动 squash merge）。

## Current status
骨架建立中。`init` 负责人：H2 建库、种子数据、`/init/status`、CI 守卫；成员：按 `docs/02-接口契约.md` 实现各自模块。