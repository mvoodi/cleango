# syntax=docker/dockerfile:1

# Build stage: compiles the jar with Maven (the wrapper jar is not kept in the repository).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY config config
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package \
    && cp target/cleango-backend-*.jar app.jar

# Run stage: a small JRE image, a non-root user and a volume for uploaded files.
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S cleango && adduser -S cleango -G cleango \
    && mkdir -p /data/uploads && chown -R cleango:cleango /data
WORKDIR /app
COPY --from=build /app/app.jar app.jar
USER cleango
ENV UPLOAD_DIR=/data/uploads \
    TZ=Asia/Bishkek
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=10 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
