# Stage 1: download dependencies once (cached layer)
FROM maven:3.9-eclipse-temurin-17 AS deps
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Stage 2: unit tests (used by the backend-tests compose service)
FROM deps AS test
COPY src ./src
CMD ["mvn", "-B", "test"]

# Stage 3: build the jar
FROM test AS build
RUN mvn -B -q package -DskipTests

# Stage 4: small runtime image
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
