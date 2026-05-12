# Build context: repository root (see docker-compose build.context)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY pom.xml .
COPY conversion-service ./conversion-service
RUN mvn -B -q -f conversion-service/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends libreoffice-writer \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /w/conversion-service/target/conversion-service-0.0.1-SNAPSHOT.jar app.jar

ENV CONVERSION_OUTPUT_DIR=/app/output \
    LIBREOFFICE_PATH=soffice

RUN mkdir -p /app/output

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
