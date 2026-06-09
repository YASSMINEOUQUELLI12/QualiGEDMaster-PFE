# Build from repository root (see docker-compose)
# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY pom.xml .
COPY document-service ./document-service
# Cache Maven + retry : évite les échecs SSL transitoires vers repo.maven.apache.org
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -f document-service/pom.xml dependency:go-offline -DskipTests || true && \
    (mvn -B -q -f document-service/pom.xml package -DskipTests \
     || sleep 5 && mvn -B -q -f document-service/pom.xml package -DskipTests)

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /w/document-service/target/document-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
