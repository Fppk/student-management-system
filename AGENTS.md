# 学生管理系统（本科大作业）

> Purpose: 五人大作业。Spring Boot 3.2 + H2 文件库 + MyBatis-Plus + Thymeleaf 的课程大作业，覆盖《企业级架构开发技术》前四章的技能点（入门/配置/持久层/Web）。
>
> **开工三连：`git pull --rebase` → 读完本文件 → 跑一次自检（见下）。本文件没写的规则 = 不许自己决定。**

## Getting started
- Start here: `backend/`（工程本体）、`docs/`（契约与流程）
- Main steps: `git clone` → `cd backend` → `./mvnw spring-boot:run`（Windows 用 `mvnw.cmd`）→ 打开 http://localhost:8080
- Result: 启动后访问 `/init/status` 看到「数据库 / 表 / 种子」全部 OK，即为基线可用。

## 仓库怎么用（所有人相同）

**这是五个人的共同仓库，没有角色分工、没有专属目录。** 任何人都可以改任何文件，规则只有四条：

1. **改动必须走 PR**，不直接 push `main`（分支保护强制）。
2. **CI 全绿才允许合并**，合并由 `auto-merge` 自动完成；红了自己修，不要绕过。
3. **公共契约文件（下表）改动时，PR 描述里写一句为什么**；CI 会在检查结果里标出“本次动了契约”，供所有人看见，但不拦人。
4. **技术定案不许单方面改**：要换版本、换数据库、加 ORM，先改 `docs/02-接口契约.md` 走 PR，合并后才能改代码。

### 公共契约文件（可以改，但改之前说明理由）

| 文件 | 为什么特殊 |
| --- | --- |
| `backend/pom.xml` | 所有人共用一套依赖与版本；一个人改错，五个人的构建一起红 |
| `backend/src/main/resources/application*.yml` | 数据源、端口、profile 是共同前提 |
| `backend/src/main/resources/schema.sql` / `data.sql` | 表结构与演示数据是共同前提，改了会影响所有人的库 |
| `backend/src/main/java/edu/student/common/**` | `Result` 与全局异常是所有接口的返回格式 |
| `backend/tools/AiGuard.java`、`.github/**`、`commitlint.config.cjs` | 守卫本身，改了等于改所有人的红线 |
| `AGENTS.md`、`CLAUDE.md`、`docs/**` | 规则与契约 |

### 业务模块（谁都可以写，各自别冲突）

`backend/src/main/java/edu/student/{student,course,enrollment,system}/` 与对应 `templates/`。
同一个模块同时有两个人在改时，先看 PR 列表，避免重复实现。**新接口先写进 `docs/02-接口契约.md`**，再实现。

## 技术定案（改之前必须走 PR）

- Java **17**，Spring Boot **3.2.0**，MyBatis-Plus **spring-boot3-starter 3.5.18**，H2 **2.2.224**（固定版本，禁止 `latest`），Thymeleaf。**不用 Lombok**（不同 JDK 版本会崩，实测过）。
- 数据源：**H2 文件库** `backend/db/students`（`MODE=MySQL`），**不引入 MySQL、Druid、JPA**。
- 时间：`LocalDateTime`，统一 `UTC+8` 显示；主键：`@TableId(type = IdType.AUTO)`。
- 响应包装：一律使用 `common/Result<T>`；异常交给 `common/GlobalExceptionHandler`。

## 提交前自检（所有人、所有 AI 都执行这条）

```bat
cd backend
mvnw.cmd -B -ntp validate        :: Windows
./mvnw   -B -ntp validate        # Linux
```

- 该命令编译并运行 **AiGuard（纯 Java）**：检查二进制/大文件、SQL 越界、提交信息格式、以及“是否动了公共契约文件”（动了只提示，不拦）。
- 编译检查：`mvnw.cmd -B -ntp -DskipTests compile`。
- **全程不依赖 bash / node / 任何 `.sh` 脚本。**

## Change rules
- May change: 任何文件，只要走 PR 且 CI 绿。
- Do not change: 直接 push `main`；把 `backend/db/`、`backend/target/`、`.env` 提交进仓库（已 gitignore）。
- Commit 格式见 `docs/commit规范.md`；合并走 `docs/零审查流程.md`（CI 全绿自动 squash merge）。

## Current status
骨架已可用：启动类、`Result`/全局异常、H2 建表与种子、`/init/status` 自检、AiGuard、CI 与自动合并。业务模块为空目录，接口契约待写。