# Stage 1: build the jar. Dependencies are fetched first so Docker can cache them.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Stage 2: a small image with only Java and the application.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/stockwise.jar .
RUN useradd --system stockwise
USER stockwise
# A container is assumed to be a real deployment unless told otherwise.
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "stockwise.jar"]
