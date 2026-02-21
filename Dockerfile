# ---- Frontend (Debian; install Rollup native binary explicitly due to npm optionalDeps bug) ----
FROM node:20-bookworm-slim AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm ci --omit=optional || npm install
# npm often skips optional deps (rollup native binary); install explicitly for build platform
RUN npm install @rollup/rollup-linux-x64-gnu --no-save
COPY frontend .
RUN npm run build

# ---- Backend build (no mvnw in repo; use Maven image) ----
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B || true

COPY src src
COPY --from=frontend /app/frontend/dist src/main/resources/static

RUN mvn package -DskipTests -B

# ---- Run ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN adduser -D -u 1000 appuser
USER appuser

COPY --from=build /app/target/*.jar app.jar

# Cloud Run, Railway, Render, Fly.io usam PORT em runtime
ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -jar -Dserver.port=${PORT} app.jar"]
