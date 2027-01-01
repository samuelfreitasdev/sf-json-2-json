# Running and debugging

## Requirements

- **Docker**, for PostgreSQL and for the tests that use Testcontainers. It is all you need to
  run the app in containers.
- **JDK 21+** on the `PATH` to build and run from the sources; `.sdkmanrc` names the one used
  locally. Always use the Gradle wrapper.
- No Node.js install is needed: the build downloads the version the web client pins.

The [`Makefile`](../Makefile) has shortcuts for both ways; `make` lists them.
[Getting started](getting-started.md) is the short version of this page.

## Running in Docker

```bash
make up      # build the image and start the app and PostgreSQL
make logs    # follow the app
make stop    # stop them; `make up` starts them again with the same data
```

The [`Dockerfile`](../Dockerfile) builds the app inside a JDK image (Gradle and Node.js are
downloaded there), without the tests, and runs it on a JRE as a non-root user. It follows Spring
Boot's container image guidance: the jar is extracted into layers (dependencies, then our code), and
a training run at build time fills the JVM's AOT cache, so the app starts in about 1.3 s. The `app`
service in [`compose.yaml`](../compose.yaml) points it at the `db` service through
`SPRING_R2DBC_URL` and `SPRING_FLYWAY_URL`, and waits for the database to be ready. It sits in
the `app` profile, so a plain `docker compose up` and `bootRun` start only PostgreSQL.
`APP_PORT=8081 make up` publishes it on another port.

## Running from the sources

| Command      | What it does                                                         |
|--------------|----------------------------------------------------------------------|
| `make setup` | Checks for Java 21+ and Docker, downloads Gradle, the dependencies and Node.js, and compiles everything |
| `make build` | `./gradlew build`: compile, tests and formatting check               |
| `make run`   | `./gradlew :sf-app:bootRun`, described below                         |
| `make db`    | Starts only PostgreSQL                                               |
| `make format`| `./gradlew spotlessApply`                                            |

`make run` (or `./gradlew :sf-app:bootRun`) builds the web client, starts PostgreSQL from [`compose.yaml`](../compose.yaml) (through
`spring-boot-docker-compose`), applies the Flyway migrations and starts the service:

| URL                                      | What                                       |
|------------------------------------------|--------------------------------------------|
| `http://localhost:8080`                  | [Web UI](web-ui.md)                        |
| `http://localhost:8080/swagger-ui.html`  | Swagger UI for the [REST API](rest-api.md) |
| `http://localhost:8080/v3/api-docs`      | OpenAPI document                           |
| `http://localhost:8080/actuator/health`  | Health, with the database status           |

The database is `sf-json-2-json` on `localhost:5432` (user and password `postgres`). To run it
on its own:

```bash
docker compose up -d
```

### Configuration

Connection settings live in [`gradle.properties`](../gradle.properties) (`db.*` for R2DBC,
`flyway.*` for the migrations, which need JDBC) and are copied into `application.yml` when the
resources are processed. Override them for one run with `-P`, or at runtime with Spring's
environment variables:

```bash
./gradlew :sf-app:bootRun -Pdb.url=r2dbc:postgresql://db-host:5432/sf-json-2-json \
  -Pflyway.url=jdbc:postgresql://db-host:5432/sf-json-2-json
```

### Request size

Inputs are expected to be **up to 4 MB** of JSON. The service refuses a request body over 256 KB
with `413 Content Too Large`, so raise the limit with the `MAX_BODY_SIZE` environment variable to
accept inputs that large:

```bash
MAX_BODY_SIZE=4MB make up     # in Docker
MAX_BODY_SIZE=4MB make run    # from the sources
```

The limit counts the whole body: with `/api/transform`, that is the specification too.

The whole body is held in memory, and a transformation can need about 15 times the size of its
input, so raise the JVM's heap along with the limit.

## Working on the web client

For hot reload, run the Vite dev server next to the API:

```bash
./gradlew :sf-app:bootRun          # API on :8080
cd sf-webcli && npm install && npm run dev   # UI on :3000, /api proxied to :8080
```

`npm` can be a local Node.js 26 or the one the build downloaded in `sf-webcli/.gradle/nodejs`.
See [`sf-webcli/CLAUDE.md`](../sf-webcli/CLAUDE.md) for the client's layout.

## Debugging

### The service

Start it suspended, waiting for a debugger on port 5005, then attach from the IDE
(IntelliJ IDEA: *Run → Attach to Process*, or a *Remote JVM Debug* configuration on `localhost:5005`):

```bash
./gradlew :sf-app:bootRun --debug-jvm
```

Or run the shared IntelliJ configuration [`.run/Application.run.xml`](../.run/Application.run.xml)
in debug mode, after `docker compose up -d`. DevTools restarts the app when classes are
recompiled.

Useful breakpoints: `TransformationController` (requests), `SpecRunner.run`
(one transformation) and `TransformationExecutor.executeTransformation` in
`internal/run` (one mapping). [How it works](how-it-works.md) explains the path between
them.

### The library

Run a test in debug mode from the IDE, or from Gradle (it waits on port 5005):

```bash
./gradlew :sf-json-transformer:test --tests '*ArithmeticOperationTest*' --debug-jvm
```

To reproduce a problem, add a scenario file in
[`transforms/scenarios`](../sf-json-transformer/src/test/resources/transforms/scenarios)
(`description`, `input`, `spec`, `expected` or `expectedError`); `SpecScenarioTest` runs it.

### A spec

- Open it in the [Debugger](web-ui.md#debugger) and turn on highlighting to see what each mapping
  read and wrote; a mapping that wrote nothing matched nothing in the input.
- From the command line, the trace endpoint returns the same information:

  ```bash
  curl -s localhost:8080/api/transform/trace -H 'Content-Type: application/json' \
    -d '{"input": {"a": 1}, "specification": {"mappings": [{"source": "$.a", "target": "$.b"}]}}'
  ```

### Logs and data

- Each transformation logs its duration at `DEBUG`:
  `./gradlew :sf-app:bootRun --args='--logging.level.br.com.sf.json2json=DEBUG'`.
- Errors reach the client as RFC 9457 problems (`title` + `detail`), so the message the UI shows
  is the library's.
- Query the stored specs:

  ```bash
  docker exec -it sf-json-2-json-postgres psql -U postgres -d sf-json-2-json \
    -c 'select name, version, is_active from specification order by name, version'
  ```

## Building and testing

```bash
./gradlew build                                   # compile, tests, format and API checks
./gradlew :sf-json-transformer:test               # library tests only (no Docker needed)
./gradlew spotlessApply                           # format the code (ktfmt)
./gradlew :sf-json-transformer:publishToMavenLocal
```

`./gradlew build` needs Docker: the `sf-app` and `sf-repository` tests start PostgreSQL with
Testcontainers.

## Troubleshooting

| Symptom                                         | Cause and fix                                                         |
|-------------------------------------------------|-----------------------------------------------------------------------|
| `bootRun` fails to start the database           | Docker is not running, or port 5432 is taken by another PostgreSQL.   |
| `build` fails on `spotlessKotlinCheck`          | Formatting: run `./gradlew spotlessApply`.                            |
| `build` fails on `checkKotlinAbi`               | The public API changed: if intended, run `./gradlew updateKotlinAbi` and commit the dump. |
| The UI shows a blank page at `:8080`            | The client was not bundled: run `./gradlew :sf-webcli:bundle` and restart. |
