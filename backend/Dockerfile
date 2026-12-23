FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN chmod +x ./gradlew && ./gradlew --no-daemon dependencies || true

COPY src ./src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S citelens && adduser -S citelens -G citelens
COPY --from=builder --chown=citelens:citelens /workspace/build/libs/app.jar /app/app.jar

ENV JAVA_TOOL_OPTIONS="-Xms256m -Xmx640m"
USER citelens
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
