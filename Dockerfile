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
 && cp "$(ls sf-app/build/libs/*.jar | grep -v -- '-plain.jar')" app.jar \
 && java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# Run: a JRE and the extracted jar, as a non-root user. Each layer is its own COPY, from the one
# that changes least (dependencies) to the one that changes most (our code), so an image that only
# changes the code reuses the others.
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 app \
 && install -d -o app /app
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
# A training run fills the JVM's AOT cache (classes loaded and linked, objects built) while the
# Spring context starts, then exits. It runs on this JRE because the cache only works on the JVM
# that wrote it. It runs as the app user, as the app does, and removes the log it writes, which the
# app opens again at startup. There is no database at build time, so Flyway is off for this run.
# The cache also needs a GC other than ZGC on Java 25, so the app runs on the default G1.
USER app
RUN java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -Dspring.flyway.enabled=false \
    -jar app.jar \
 && rm -f /tmp/spring.log*
EXPOSE 8080
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]
