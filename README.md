# 学生管理系统（大作业）

> Spring Boot 3.2 + H2 文件库 + MyBatis-Plus + Thymeleaf。**不需要安装任何数据库。**

## 一、组员（Windows）三步

1. 安装 **JDK 17**（`java -version` 能看到 17 即可）；
2. 在仓库根目录执行：
   ```bat
   cd backend
   mvnw.cmd spring-boot:run
   ```
   第一次会自动下载依赖（`.mvn/wrapper` 自带 Maven，不需要单独装 Maven）。
3. 浏览器打开 **http://localhost:8080/init/status** —— 看到 `initState: OK`、四张表都有行数，就成功了。

**不需要：** 安装 MySQL、装 Node、装 bash、手动导入 SQL。数据库文件会在 `backend/db/` 里自动生成（已在 gitignore，不会进版本库）。

## 二、负责人（Linux）

```bash
cd backend && ./mvnw spring-boot:run
```

## 三、提交前自检（Windows 与 Linux 同一套）

```bat
cd backend
mvnw.cmd -B -ntp validate -Downer=<你的模块>     :: student / course / enrollment / system
```

AiGuard 是纯 Java 程序（`backend/tools/AiGuard.java`），检查禁区文件、二进制文件、模块越界、SQL、提交信息格式；
**Windows 和 Linux 运行的是同一个 Java 文件，不依赖 bash 或 node。**

## 四、想查看数据库内容

启动后访问 **http://localhost:8080/h2-console**（仅 dev）：
- JDBC URL：`jdbc:h2:file:./db/students;MODE=MySQL;DATABASE_TO_LOWER=TRUE;...`（从 `/init/status` 页面可复制）
- 用户名 `sa`，密码空。

## 五、重置数据

关闭应用 → 删除 `backend/db/` 目录 → 重新启动。种子数据会自动重新灌入。

## 六、规则

- 目录所有权、禁区文件、提交规范：见 `AGENTS.md` 与 `docs/`；AI 工具读 `AGENTS.md`（`CLAUDE.md` 指向它）。
- 合并：CI 全绿自动 squash merge，见 `docs/零审查流程.md`。