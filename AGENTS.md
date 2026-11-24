# 学生管理系统（本科大作业）

> Purpose: 五人大作业。Spring Boot 3.2 + H2 文件库 + MyBatis-Plus + Thymeleaf，覆盖《企业级架构开发技术》前四章技能点。

## 给所有同学 & AI Agent 的黄金 4 步

1. **同步与自检**：`git pull --rebase`，然后在 `backend/` 下运行 `./mvnw -B -ntp test`（Windows 用 `mvnw.cmd -B -ntp test`）。
2. **开分支开发**：不要直接改 `main`。建分支 `git checkout -b feat/<模块>-<简述>`（例如 `feat/system-login`）。
3. **只改自己模块的文件（垂直隔离）**：每个功能按业务模块垂直开发，尽量不改其他模块与公共契约文件。
4. **提交与合并**：改完运行 `./mvnw -B -ntp validate` 与 `test`，确认通过后推分支提 PR（PR 标题按 `<type>(<scope>): <subject>` 格式），CI 全绿自动合并。

## 启动与演示地址

- 启动命令（在 `backend/` 目录下）：
  - Windows：`mvnw.cmd spring-boot:run`
  - Linux / macOS：`./mvnw spring-boot:run`
- 演示页面：
  - 首页概览：http://localhost:8080/
  - 学生管理：http://localhost:8080/students
  - 课程管理：http://localhost:8080/courses
  - 选课与成绩：http://localhost:8080/enrollments
  - 自检接口：http://localhost:8080/init/status
  - H2 控制台：http://localhost:8080/h2-console（dev 环境，JDBC URL `jdbc:h2:file:./db/students;...`，用户 `sa`，密码空）

## 模块垂直边界（避免多人冲突）

不按 DAO / Service / Controller 水平分工，而是**按业务垂直分包**，每个模块自己管好自己的后端与页面：

| 模块 | 后端包路径 | 前端模板 | 当前状态 |
| --- | --- | --- | --- |
| `init` | `edu.student.init` | `templates/home.html` | ✅ 首页与初始化就绪 |
| `student` | `edu.student.student` | `templates/students.html` | ✅ 分页/搜索/增删改查完成 |
| `course` | `edu.student.course` | `templates/courses.html` | ✅ 分页/搜索/增删改查完成 |
| `enrollment` | `edu.student.enrollment` | `templates/enrollments.html` | ✅ 选课/容量校验/退课/成绩录入完成 |
| `system` | `edu.student.system` | 待建（如 `login.html`） | ⏳ 待扩展（登录认证、用户管理） |

### 公共契约文件（可改，但请尽量保持稳定）

- `backend/pom.xml`、`backend/src/main/resources/application*.yml`
- `backend/src/main/resources/schema.sql`、`data.sql`
- `backend/src/main/java/edu/student/common/**`（`Result<T>`、`GlobalExceptionHandler`、`BizException`、`MybatisPlusConfig`）
- `backend/src/main/resources/templates/fragments/layout.html`（公共导航与样式）
- `docs/02-接口契约.md`、`AGENTS.md`

## 技术定案

- Java **17**（需完整 JDK，确保 `javac -version` 可用），Spring Boot **3.2.0**，MyBatis-Plus **3.5.18**，H2 **2.2.224**，Thymeleaf。**不用 Lombok**。
- 数据源：H2 文件库 `backend/db/students`（`MODE=MySQL`），**不引入 MySQL、Druid、JPA**；测试统一使用 `jdbc:h2:mem:...` 内存库。
- 响应包装：所有 REST 接口返回 `Result<T>`；业务异常直接抛 `BizException`，由 `GlobalExceptionHandler` 统一处理。

## Change rules

- May change: 任何业务模块代码与页面，走 PR 且 CI 绿即可合并。
- Do not change: 不要直接 push `main`；不要提交 `backend/db/`、`target/`、`*.log`、`*.png`、`.env`。
- Commit 格式见 `docs/commit规范.md`；合并流程见 `docs/零审查流程.md`。
