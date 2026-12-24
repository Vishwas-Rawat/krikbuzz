# Step 1: build the jar with Maven (Java 17)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Download dependencies first, so Docker can reuse them when only the code changes
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# Step 2: run the jar on a small Java image (no Maven, no source code)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/krikbuzz-backend-0.0.1-SNAPSHOT.jar app.jar
# Render gives the port in the PORT env variable; application.properties reads it
EXPOSE 8080
# Keep memory small for the free plan (512 MB)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
