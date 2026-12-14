FROM eclipse-temurin:27-jre

WORKDIR /app
COPY target/gym.jar /app/gym.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/gym.jar"]
