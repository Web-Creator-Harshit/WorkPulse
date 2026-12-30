FROM maven:3.9-eclipse-temurin-26 AS build

WORKDIR /app

COPY pom.xml .
COPY src src

RUN mvn -B -Dmaven.wagon.http.retryHandler.count=5 -DskipTests package

FROM eclipse-temurin:26-jre

WORKDIR /app

RUN useradd -r -u 1001 appuser

COPY --from=build /app/target/*.jar app.jar

USER appuser

EXPOSE 8000

ENTRYPOINT ["java","-jar","app.jar"]