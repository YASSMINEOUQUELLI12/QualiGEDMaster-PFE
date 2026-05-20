
# Build stage: eclipse-temurin JDK + apt maven (évite jvm.cfg corrompu sur maven:3.9-*)
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /w
RUN apt-get update \
    && apt-get install -y --no-install-recommends maven \
    && rm -rf /var/lib/apt/lists/*
=======
# Build from repository root (see docker-compose)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w

COPY pom.xml .
COPY storage-service ./storage-service
RUN mvn -B -q -f storage-service/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /w/storage-service/target/storage-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8088
=======
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
