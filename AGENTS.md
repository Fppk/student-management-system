# 学生管理系统（AI 协作指南）

> **核心原则：提需求的人不需要懂代码、模块或 Git 规范。**
> 用户可能只说一句大白话（如“*这里报错了*”“*加个按专业筛选*”）或发一张截图。**由 AI 自己根据下表定位文件、完成修改、跑通测试并提 PR。**

## 一、AI 执行四步（所有修改通用）

1. **同步并开分支**（禁止直接改 `main`）：
   ```bash
   git pull --rebase
   git checkout -b feat/short-desc
   ```
2. **定位文件并修改**：按下面“页面与模块路由表”找到对应前后端文件。**改后端时，如果需要同步改页面/JS/接口，可在同一个分支、同一个 PR 内一并完成。**
3. **本地自检（必须全绿）**：
   - Linux / macOS：`cd backend && ./mvnw -B -ntp clean verify`
   - Windows：`cd backend && mvnw.cmd -B -ntp clean verify`
4. **提交并提 PR**：用清晰的提交信息（如 `feat: 新增按专业筛选学生`），推分支并提 PR，CI 全绿后自动合并。

---

## 二、页面 / URL 到代码文件路由表（截图/报错按图索骥）

当用户只描述页面现象或发截图时，直接按页面路径定位文件：

| 页面 / 功能 | 浏览器 URL | 后端入口（Controller / Service） | 前端模板与脚本 |
| --- | --- | --- | --- |
| 首页概览 & 看板 | `/` | `edu.student.init.HomeController`<br>`edu.student.web.controller.DashboardApiController` | `templates/home.html`<br>`static/js/pages/home.js` |
| 学生管理 & 成绩单 | `/students` | `edu.student.student.controller.*`<br>`edu.student.student.service.*` | `templates/students.html`<br>`static/js/pages/students.js` |
| 课程管理 & 名单 | `/courses` | `edu.student.course.controller.*`<br>`edu.student.course.service.*` | `templates/courses.html`<br>`static/js/pages/courses.js` |
| 选课与成绩录入 | `/enrollments` | `edu.student.enrollment.controller.*`<br>`edu.student.enrollment.service.*` | `templates/enrollments.html`<br>`static/js/pages/enrollments.js` |
| 成绩分析 | `/analytics` | `edu.student.web.controller.Analytics*`<br>`edu.student.web.service.AnalyticsService` | `templates/analytics.html`<br>`static/js/pages/analytics.js` |
| 学业预警 | `/warnings` | `edu.student.web.controller.Warning*`<br>`edu.student.web.service.WarningService` | `templates/warnings.html`<br>`static/js/pages/warnings.js` |
| 学生个人中心 | `/my` | `edu.student.student.controller.StudentPortal*` | `templates/student-portal.html`<br>`static/js/pages/student-portal.js` |
| 系统登录 & 账号管理 | `/login` · `/users` | `edu.student.system.controller.*`<br>`edu.student.system.service.AuthService` | `templates/login.html`、`users.html`<br>`static/js/pages/login.js`、`users.js` |
| 公共样式 / 导航 / 工具 | 全局 | `edu.student.common.*`（`Result` / `GlobalExceptionHandler` / `BizException`） | `templates/fragments/layout.html`<br>`static/css/app.css`、`static/js/api.js`、`ui.js` |
| 错误页 | 404 / 500 | `edu.student.common.GlobalExceptionHandler` | `templates/error/404.html`、`500.html` |

> 文件根目录缩写：`backend/src/main/java/` 与 `backend/src/main/resources/`。

---

## 三、不可破坏的底线（高危操作必读）

1. **技术栈固定**：Java **17**（确保 `javac -version` 可用）、Spring Boot **3.2.0**、MyBatis-Plus **3.5.18**、H2 **2.2.224**、Thymeleaf。**禁止引入 Lombok、MySQL、Druid、JPA**。
2. **禁止提交的文件**：`backend/db/`、`target/`、`*.log`、`*.mv.db`、`*.lock.db`、`.env`、临时调试截图。
3. **禁止在 Java 里写建表/改表 SQL**：表结构统一放在 `backend/src/main/resources/schema.sql`；测试统一用 `jdbc:h2:mem:...` 内存库，不碰本地文件库。
4. **修改 `schema.sql` 时**：必须保证 `SmokeTest`、`ModuleCrudTest`、`ApiV1Test` 全部通过。
5. **鉴权与三角色 RBAC**：`app.auth.enabled` 默认为 `true`（仅业务隔离单测可覆写关闭）。所有 `/api/**` 均受 `AuthInterceptor` 拦截并校验角色与数据归属：`ROLE_ADMIN` 全权限、`ROLE_TEACHER` 只读+录分、`ROLE_STUDENT` 仅限 `/my` 与 `/api/my/**`（严禁看见或操作管理后台）。
6. **响应格式统一**：所有 `/api/**` REST 接口统一返回 `Result<T>`；业务校验失败直接抛 `BizException(code, message)`，不要在 Controller 里手写 `try/catch`。
