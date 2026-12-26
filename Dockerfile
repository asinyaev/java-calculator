FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/ src/
RUN mvn -B -ntp verify

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=build /build/target/calculator.jar .
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "calculator.jar"]
CMD ["--server"]
