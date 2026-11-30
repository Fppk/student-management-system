# 学生管理系统（大作业）

> Spring Boot 3.2 + H2 文件库 + MyBatis-Plus + Thymeleaf。**不需要安装任何数据库。**

## 一、三步跑起来（Windows）

1. 安装 **JDK 17**（`java -version` 能看到 17 即可）；
2. 在仓库根目录执行：
   ```bat
   cd backend
   mvnw.cmd spring-boot:run
   ```
   第一次会自动下载依赖（`.mvn/wrapper` 自带 Maven，不需要单独装 Maven）。
3. 浏览器打开 **http://localhost:8080/login** 登录使用（或访问 **http://localhost:8080/init/status** 检查数据库初始化是否 `initState: OK`）。

### 内置初始化账号（来自 `data.sql`）

| 角色 | 用户名 | 密码 | 权限范围 |
| --- | --- | --- | --- |
| 管理员 (`ROLE_ADMIN`) | `admin` | `admin123` | 全部管理功能、系统账号与运维工具 |
| 教师 (`ROLE_TEACHER`) | `teacher` | `teacher123` | 查看看板/学生/课程/分析/预警、录入成绩 |
| 学生 (`ROLE_STUDENT`) | `2024002201` ~ `2024002210` | `student123` | 专属个人学业中心 `/my`（个人成绩单、选课与退课） |

> - 管理员在后台新增学生时，系统会自动生成同名学号登录账号（默认密码 `student123`），并在修改学号/删除学生时自动同步或注销账号。
> - `dev` 模式下仅在空库首次启动时导入 `data.sql`，后续重启不会覆盖你在页面中手工修改的数据；`prod` 模式下若用户表为空会自动引导创建 `admin` 账号（可通过环境变量 `APP_ADMIN_PASSWORD` 指定初始密码）。

**不需要**：安装 MySQL、装 Node、装 bash、手动导入 SQL。数据库文件自动生成在 `backend/db/`（已在 gitignore，不进版本库）。

Linux 同一条命令换成 `./mvnw spring-boot:run`。

## 二、提交前自检（Windows 与 Linux 同一套）

```bat
cd backend
mvnw.cmd -B -ntp validate
```

AiGuard 是纯 Java 程序（`backend/tools/AiGuard.java`），检查二进制文件、大文件、Java 里的建表 SQL、提交信息格式，并在改动公共契约文件时给出提示；
**两个系统跑的是同一个 Java 文件，不依赖 bash 或 node。**

## 三、查看数据库内容

启动后访问 **http://localhost:8080/h2-console**（仅 dev）：
- JDBC URL 从 `/init/status` 页面可复制（`jdbc:h2:file:./db/students;MODE=MySQL;...`）
- 用户名 `sa`，密码空。

## 四、重置数据

关闭应用 → 删除 `backend/db/` 目录 → 重新启动。种子数据会自动重新灌入。

## 五、规则

- 仓库没有角色分工，所有人权限相同：**走 PR、CI 全绿自动合并**，见 `AGENTS.md` 与 `docs/零审查流程.md`。
- Commit 格式见 `docs/commit规范.md`；接口先写进 `docs/02-接口契约.md` 再实现。
- AI 工具读 `AGENTS.md`（`CLAUDE.md` 指向它）。

## 六、用 Docker 运行（可选）

不想安装 JDK / Maven 时，在仓库根目录执行：

```bash
docker compose up --build
```

浏览器打开 **http://localhost:8080/init/status**，看到 `initState: OK` 即启动成功；停止执行 `docker compose down`。

镜像采用多阶段构建：先在临时镜像里用 Maven 编译后端，再把 jar 放进轻量 JRE 镜像。H2 数据文件挂载到宿主机 `./db/`，重建容器不会丢数据。
