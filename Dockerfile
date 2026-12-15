# syntax=docker/dockerfile:1.7

FROM node:22-alpine AS frontend

WORKDIR /frontend
ADD https://github.com/Mikheil-Flammifer/MathWebFront.git#9ee1d7d4a932d411d8af99093a2e4bfacf844dff /frontend
RUN npm ci
ARG VITE_PADDLE_ENV=production
ARG VITE_PADDLE_CLIENT_TOKEN
RUN VITE_API_BASE_URL="" npm run build && rm dist/_headers

FROM maven:3.9.11-eclipse-temurin-21@sha256:6fdc855a6ed81d288ca7ca37ac6ff5e9308b612485c0801d70b25a858c83d237 AS build

WORKDIR /build

COPY pom.xml .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q dependency:go-offline

COPY src ./src
COPY --from=frontend /frontend/dist/ ./src/main/resources/hosted-frontend/

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre@sha256:d77e090ae1f6970c047b443c6f0a6c1358b0426d44432bb5a7753408cd43de0d AS runtime

RUN apt-get update \
    && DEBIAN_FRONTEND=noninteractive apt-get upgrade -y \
    && apt-get install --no-install-recommends -y ca-certificates curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --create-home app

WORKDIR /app

RUN chown app:app /app \
    && install -d -o app -g app /app/uploads /app/uploads/videos /app/uploads/images /app/upload-tmp

COPY --from=build --chown=app:app /build/target/mathweb-*.jar app.jar

USER app

ENV SPRING_PROFILES_ACTIVE=prod \
    FILE_UPLOAD_PATH=/app/uploads \
    FILE_UPLOAD_TMP_PATH=/app/upload-tmp \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl --fail --silent http://localhost:8080/actuator/health/readiness || exit 1

VOLUME ["/app/uploads", "/app/upload-tmp"]

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
