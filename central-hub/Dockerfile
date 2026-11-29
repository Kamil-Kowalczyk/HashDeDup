# First stage building the hub and creating jar file
FROM maven:3.9.11-eclipse-temurin-25 as build

WORKDIR /app

COPY src ./src
COPY pom.xml .

RUN mvn clean package

# Second stage that actually runs the central hub jar generated before
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/*.jar central-hub.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "central-hub.jar"]