FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B package
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S lino && adduser -S lino -G lino
COPY --from=build /app/target/lino-blog-1.0.0.jar app.jar
USER lino
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
