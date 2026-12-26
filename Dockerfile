FROM maven:3.9-eclipse-temurin-17 AS build
ARG SERVICE
WORKDIR /app
COPY . .
RUN mvn -q -pl ${SERVICE} -am clean package -DskipTests

FROM eclipse-temurin:17-jre
ARG SERVICE
WORKDIR /app
COPY --from=build /app/${SERVICE}/target/${SERVICE}-1.0.jar app.jar
CMD ["java","-XX:MaxRAMPercentage=60","-Xss512k","-XX:+UseSerialGC","-jar","app.jar"]
