FROM node:20-alpine AS ui
WORKDIR /ui
COPY frontend/ .
RUN npm install && npm run build

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY --from=ui /ui/dist ./src/main/resources/static
RUN mvn -q clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
CMD ["sh", "-c", "java -Xmx300m -jar app.jar --server.port=${PORT:-10000}"]
