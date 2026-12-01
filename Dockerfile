# 1단계: 빌드 (Gradle → 실행 가능한 jar)
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src

# 의존성을 먼저 받아 소스만 바뀔 때는 이 단계를 다시 하지 않는다.
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null

COPY src src
# 테스트는 Docker(Testcontainers)가 필요해 이미지 빌드에서는 건너뛴다.
RUN ./gradlew --no-daemon bootJar -x test

# 2단계: 실행
FROM eclipse-temurin:17-jre
ENV TZ=Asia/Seoul
WORKDIR /app
COPY --from=build /src/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Duser.timezone=Asia/Seoul", "-jar", "app.jar"]
