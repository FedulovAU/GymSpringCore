FROM eclipse-temurin:27-jre

WORKDIR /app
COPY target/discovery.jar /app/discovery.jar

EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/discovery.jar"]
