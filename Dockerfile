FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main src/main
RUN mvn -B -ntp -DskipTests package dependency:copy-dependencies -DincludeScope=runtime

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/target/sharecheck-1.0.0.jar /app/sharecheck.jar
COPY --from=build /build/target/dependency/ /app/lib/
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-cp", "/app/sharecheck.jar:/app/lib/*", "dev.sharecheck.App"]
