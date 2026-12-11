# Etapa 1: compila o .jar com Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

# Etapa 2: imagem final só com o Java e o .jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/pitwall-api.jar app.jar
COPY database ./database
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
