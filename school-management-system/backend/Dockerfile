# ---------- Stage 1: build the jar with Maven ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
# Copy pom.xml first: dependencies are cached in a Docker layer and only
# re-downloaded when pom.xml changes (much faster rebuilds).
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---------- Stage 2: small runtime image (JRE only, no Maven/JDK) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
# Run as a non-root user (security best practice)
RUN useradd --system --uid 1001 spring
USER spring
COPY --from=build /workspace/target/school-management-*.jar app.jar
EXPOSE 8080
# All connection settings (DB_URL, REDIS_HOST, ...) come from environment variables
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
