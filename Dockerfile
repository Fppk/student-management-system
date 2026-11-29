# 阶段 1：编译后端（临时镜像，最终不包含 JDK 和 Maven）
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY backend/ ./
# 跳过仓库的 AiGuard 校验（容器构建没有 git 上下文），只做编译打包
RUN mvn -B -ntp clean package -DskipTests -Dexec.skip=true

# 阶段 2：轻量运行镜像
FROM eclipse-temurin:17-jre
# 工作目录与本地 backend/ 保持一致，H2 数据文件路径同为 ./db/students
WORKDIR /app/backend
COPY --from=build /src/target/student-management-system-1.0.0.jar ./app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
