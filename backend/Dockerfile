# 后端镜像：多阶段构建，先把源码打成 jar，再放进精简运行时镜像
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先只复制 pom，利用 Docker 层缓存：依赖没变时不必重新下载
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# 再复制源码编译，跳过测试（测试在 CI 里跑）
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# 运行时只保留 JRE，镜像体积从约 800MB 降到约 300MB
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
ENV TZ=Asia/Shanghai

COPY --from=build /build/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]