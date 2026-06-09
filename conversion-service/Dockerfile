# Build context: repository root (see docker-compose build.context)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY pom.xml .
COPY conversion-service ./conversion-service
RUN mvn -B -q -f conversion-service/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre-jammy

# Writer seul ne suffit souvent pas pour PDF→DOC/DOCX (filtre PDF / import). Draw + Calc couvrent PDF→Office et XLSX.
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        libreoffice-writer \
        libreoffice-draw \
        libreoffice-calc \
        libreoffice-pdfimport \
        libreoffice-java-common \
        fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /w/conversion-service/target/conversion-service-0.0.1-SNAPSHOT.jar app.jar

ENV CONVERSION_OUTPUT_DIR=/app/output \
    LIBREOFFICE_PATH=soffice \
    LIBREOFFICE_PROFILE=/tmp/lo-conversion-profile \
    LIBREOFFICE_LISTENER_ENABLED=true \
    LIBREOFFICE_LISTENER_PORT=8100 \
    LIBREOFFICE_LISTENER_WARMUP_SECONDS=2 \
    SAL_USE_VCLPLUGIN=svp \
    SAL_DISABLE_OPENCL=true \
    OCR_SERVICE_URL=http://ocr-service:8087

RUN mkdir -p /app/output /tmp/lo-conversion-profile

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
