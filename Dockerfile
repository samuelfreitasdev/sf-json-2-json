# syntax=docker/dockerfile:1

# Builds and runs sf-app (the API with the web client) with no JDK or Node.js on the host.
# `make up` builds this image and starts it with PostgreSQL (see compose.yaml).

# Build: the Gradle wrapper fetches Gradle and the dependencies, and the node plugin fetches
# Node.js for the web client. Tests are left out: they start PostgreSQL with Testcontainers, which
# needs Docker inside the build (`make test` runs them on the host).
FROM eclipse-temurin:25-jdk AS build
# Node.js 26 needs libatomic, which the JDK image leaves out.
RUN apt-get update \
 && apt-get install -y --no-install-recommends libatomic1 \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon :sf-app:bootJar -x test \
 && cp "$(ls sf-app/build/libs/*.jar | grep -v -- '-plain.jar')" /workspace/app.jar

# Run: a JRE and the executable jar, as a non-root user.
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseZGC", "-jar", "/app/app.jar"]
