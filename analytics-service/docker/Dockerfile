FROM eclipse-temurin:27-jre

WORKDIR /app
COPY target/analytics.jar /app/analytics.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/analytics.jar"]
