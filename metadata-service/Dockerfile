# Build from repository root (see docker-compose)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY metadata-service /w/metadata-service
WORKDIR /w/metadata-service
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /w/metadata-service/target/metadata-service-1.0.0-SNAPSHOT.jar app.jar
EXPOSE 8088
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD bash -c 'echo > /dev/tcp/127.0.0.1/8088' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
