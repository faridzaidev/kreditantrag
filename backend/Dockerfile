# Build stage: tests run in CI, not here (Testcontainers needs a Docker daemon).
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Separate layer so dependencies are only downloaded again when the pom changes.
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build /workspace/target/kreditantrag-*.jar app.jar
USER app
EXPOSE 8080
# The security profile (demo or entra) must be set at runtime; the application refuses to start without it.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
