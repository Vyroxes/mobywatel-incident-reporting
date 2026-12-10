FROM maven:3-eclipse-temurin-27 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY lombok.config .
COPY src src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "app.jar"]
