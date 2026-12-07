# Running and debugging

## Requirements

- **JDK 21+** on the `PATH`; `.sdkmanrc` names the one used locally. Always use the Gradle
  wrapper.
- **Docker**, for PostgreSQL and for the tests that use Testcontainers.
- No Node.js install is needed: the build downloads the version the web client pins.

## Running the app

```bash
./gradlew :sf-app:bootRun
```

This builds the web client, starts PostgreSQL from [`compose.yaml`](../compose.yaml) (through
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

## Working on the web client

For hot reload, run the Vite dev server next to the API:

```bash
./gradlew :sf-app:bootRun          # API on :8080
cd sf-webcli && npm install && npm run dev   # UI on :3000, /api proxied to :8080
```

`npm` can be a local Node.js 22 or the one the build downloaded in `sf-webcli/.gradle/nodejs`.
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

Useful breakpoints: `TransformationController` (requests), `JsonPathTransformationProvider.run`
(one transformation) and `TransformationExecutor.executeTransformation` in
`components/services` (one mapping). [How it works](how-it-works.md) explains the path between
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
    -d '{"input": {"a": 1}, "specification": {"pathMappings": [{"source": "$.a", "target": "$.b"}]}}'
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
| `build` fails on `checkLegacyAbi`               | The public API changed: if intended, run `./gradlew updateLegacyAbi` and commit the dump. |
| The UI shows a blank page at `:8080`            | The client was not bundled: run `./gradlew :sf-webcli:bundle` and restart. |
