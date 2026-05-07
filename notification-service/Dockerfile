FROM eclipse-temurin:17-jdk

WORKDIR /app

# Install Maven
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*

# Copy only the notification-service files
COPY pom-standalone.xml ./pom.xml
COPY src ./src

# Build the jar using Maven directly
RUN mvn clean package -DskipTests

EXPOSE 8085

CMD ["java", "-jar", "target/notification-service-0.0.1-SNAPSHOT.jar"]
