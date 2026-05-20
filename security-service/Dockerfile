# Build from repository root (see docker-compose)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY pom.xml .
COPY security-service ./security-service
RUN mvn -B -q -f security-service/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /w/security-service/target/security-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8091
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
