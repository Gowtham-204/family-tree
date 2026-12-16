# Stage 1: Build React + Vite frontend
FROM node:22-alpine AS frontend-build
WORKDIR /frontend
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# Stage 2: Build Spring Boot 3 (Java 25) backend with bundled frontend static assets
FROM maven:3.9.15-eclipse-temurin-25-alpine AS backend-build
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend-build /frontend/dist ./src/main/resources/static
RUN mvn -B package -DskipTests

# Stage 3: Minimal non-root Java 25 runtime
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S kinleaf && adduser -S kinleaf -G kinleaf
WORKDIR /app
RUN mkdir -p /app/uploads && chown -R kinleaf:kinleaf /app
COPY --from=backend-build /backend/target/family-tree-1.0.0.jar /app/app.jar
USER kinleaf
ENV PORT=8080
ENV UPLOAD_DIR=/app/uploads
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]
