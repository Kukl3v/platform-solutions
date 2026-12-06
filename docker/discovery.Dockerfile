FROM gcr.io/distroless/java25-debian13:nonroot

WORKDIR /application

ARG JAR_FILE=discovery/build/libs/discovery-0.0.1.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8761

ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
