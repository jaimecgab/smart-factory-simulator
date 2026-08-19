FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre
RUN groupadd --system factory && useradd --system --gid factory factory
WORKDIR /app
RUN mkdir /app/data && chown factory:factory /app/data
COPY --from=build --chown=factory:factory /workspace/target/smart-factory-simulator-1.0.0.jar app.jar
USER factory
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
