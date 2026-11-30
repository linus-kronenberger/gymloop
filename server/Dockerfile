FROM eclipse-temurin:21-jdk AS builder
WORKDIR /workspace

COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY core ./core
COPY server ./server

RUN sed -i '/include(":app:/d' settings.gradle.kts \
    && chmod +x gradlew \
    && ./gradlew :server:installDist --no-daemon -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl

COPY --from=builder /workspace/server/build/install/server ./

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=15s --retries=5 \
  CMD curl -fsS http://localhost:8080/health || curl -fsS http://localhost:8080/ || exit 1

ENTRYPOINT ["./bin/server"]
