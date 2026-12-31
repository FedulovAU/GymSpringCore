FROM maven:3-eclipse-temurin-27 AS build

WORKDIR /build
COPY pom.xml ./
COPY gym-service/pom.xml gym-service/
COPY discovery-service/pom.xml discovery-service/
COPY analytics-service/pom.xml analytics-service/
COPY gym-service/src gym-service/src
COPY discovery-service/src discovery-service/src
COPY analytics-service/src analytics-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:27-jre AS gym
WORKDIR /app
COPY --from=build /build/gym-service/target/gym.jar /app/gym.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/gym.jar"]

FROM eclipse-temurin:27-jre AS discovery
WORKDIR /app
COPY --from=build /build/discovery-service/target/discovery.jar /app/discovery.jar
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/discovery.jar"]

FROM eclipse-temurin:27-jre AS analytics
WORKDIR /app
COPY --from=build /build/analytics-service/target/analytics.jar /app/analytics.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/analytics.jar"]
