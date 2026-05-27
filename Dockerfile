FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN addgroup --system --gid 1001 flow && \
    adduser --system --uid 1001 --gid 1001 flow
COPY --from=build /app/target/flow-workflow-builder-1.0.0.jar app.jar
RUN chown flow:flow app.jar
USER flow
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
