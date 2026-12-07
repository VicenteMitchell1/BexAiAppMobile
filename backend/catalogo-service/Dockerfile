FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY pom.xml .
COPY catalogo-service/pom.xml catalogo-service/
COPY movimientos-service/pom.xml movimientos-service/
COPY alertas-service/pom.xml alertas-service/
COPY api-gateway/pom.xml api-gateway/
COPY catalogo-service/src catalogo-service/src
RUN mvn -pl catalogo-service -DskipTests clean package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache wget
COPY --from=build /workspace/catalogo-service/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
