# CLAUDE.md

Guidance for Claude Code when working in this repository.

## What this project is

**sf-json2json** is a Kotlin library that transforms one JSON document into another using
declarative **JSONPath** specifications (`source` path → `target` path, plus constants, lookup
tables and arithmetic/string/boolean/date operations). Around the library there is a Spring Boot
(WebFlux + R2DBC) service that stores and versions specifications in PostgreSQL, and a React web
client (`sf-webcli`) to edit and test specs.

The library (`sf-json-transformer`) is the core product; the app and web client are showcases.

## Modules

| Module                | Role                                                                                                  |
|-----------------------|-------------------------------------------------------------------------------------------------------|
| `buildSrc`            | Convention plugin `app.base` (Kotlin JVM, Spotless/ktfmt, JUnit Platform, coroutines).                |
| `sf-core`             | Framework-free domain: transformation model (`TransformationModel`, `PathMapping`, `SourceTransform`, `LookupTable`), `Specification`, ports (`SpecificationPort`), `EntityTransformerApi`. |
| `sf-json-transformer` | The JSONPath transformation engine (implements `EntityTransformerApi`). Uses Jackson **2.x** because JsonPath's `JacksonJsonProvider`/`JacksonMappingProvider` require it. |
| `sf-repository`       | R2DBC adapter for `SpecificationPort` + Flyway migrations (`src/main/resources/db/migration`).        |
| `sf-app`              | Spring Boot 4 WebFlux app: `SpecificationController` (`/api/specification`), uses Jackson **3.x** (`tools.jackson`). |
| `sf-webcli`           | Vite + React + TypeScript UI (not included in the Gradle build; see `settings.gradle.kts`).           |

Dependency direction: `sf-app` → `sf-repository` → `sf-core` ← `sf-json-transformer`.
`sf-app` does **not** depend on `sf-json-transformer` yet (no transform endpoint exists).

## Transformer internals (`sf-json-transformer`)

Package root: `br.com.sf.json2json.transformer.api`

- `JsonEntityTransformer` – public facade (`Map` in → `Map` out), implements `EntityTransformerApi`.
- `JsonPathTransformationProvider` – orchestrates: parse/validate spec → iterate `pathMappings`;
  mappings with wildcards on both sides (`$.a[*].b` → `$.x[*].y`) are expanded per index.
- `components/services/` – `SpecificationParser` (parse + validate), `SourceValueExtractor`,
  `TransformationExecutor` (applies one `PathMapping`), `LookupService`, `PathManipulationService`.
- `components/transformation/` – operations (`ArithmeticOperations`, `BooleanOperations`,
  `ConcatenateOperation`, `DateTimeOperations`) created via `OperationFactory`.
  Note: `components/transformation/service/TransformationExecutor` is a *different* class from
  `components/services/TransformationExecutor` (operation-level vs mapping-level).
- `components/validation/` – spec validation rules (`spec/*Validator`), operator/scalar checks.
- `utils/JsonPathUtils.deeplySet` – writes a value at a definite path, creating missing parents/arrays.
- Error messages live in `src/main/resources/jsonpath_transformer_resource_bundle.properties`.

Supported operators are the `SourceTransform.AllowedOperation` enum in `sf-core`
(`LHS/RHS_STRING_CONCAT`, `ADD`, `LHS/RHS_SUB`, `MUL`, `LHS/RHS_DIV`, `AND`, `OR`, `NOT`, `XOR`,
`TO_EPOCHMILLIS`, `TO_ISO8601`). See `sf-json-transformer/README.md` for spec format examples.

## Build & run

Requires JDK 21+ on the PATH (no Gradle toolchain is pinned; `.sdkmanrc` lists the GraalVM used locally). Always use the wrapper.

```bash
./gradlew build                                   # compile + tests + spotlessCheck
./gradlew compileKotlin compileTestKotlin         # fast compile check
./gradlew :sf-json-transformer:test               # library tests
./gradlew :sf-json-transformer:test --tests '*JsonPathExtensionsTest*'
./gradlew spotlessApply                           # format (ktfmt kotlinlang style)
docker compose up -d                              # PostgreSQL on :5432 (db sf-json-2-json)
./gradlew :sf-app:bootRun                         # run the API (also starts compose via spring-boot-docker-compose)
```

DB settings live in `gradle.properties` (`db.*`, `flyway.*`) and are injected into
`sf-app/src/main/resources/application.yml` via `@token@` replacement in `processResources`.

## Conventions

- Kotlin, 4-space indent, formatted by **ktfmt (kotlinlang style)** through Spotless – run
  `./gradlew spotlessApply` before committing; `build` fails on format violations.
- Base package `br.com.sf.json2json`; domain types belong in `sf-core` and must stay free of
  Spring/Jackson/JsonPath.
- Hexagonal style: ports in `sf-core/domain/ports`, adapters in `sf-repository`.
- App layer uses coroutines (`suspend` controller/service/port methods).
- Two Jackson major versions coexist on purpose: **2.x** in `sf-json-transformer` (JsonPath),
  **3.x** in `sf-app`. Don't "unify" them without replacing JsonPath's Jackson providers.
- Dependency versions are centralized in `gradle/libs.versions.toml`; add new libs there.
- Commit messages follow Conventional Commits (`feat:`, `refactor:`, `fix:` …).

## Known gaps / work in progress

- Multi-level wildcards (`$[*].a.ids[*]` → `$.a[*].codes[*]`) are expanded by
  `PathManipulationService.expandArrayPaths` into definite mappings using `Option.AS_PATH_LIST`
  (same wildcard count keeps every index; fewer target wildcards flatten the innermost levels).
  Single-wildcard sources are not expanded and are written as a whole array by
  `TransformationExecutor.setArrayValues`. Expanded leaves must be scalars or arrays: an object leaf
  fails with `SOURCE_NOT_SCALAR`, like any definite path.
- Always build `Configuration` via `DefaultJsonPathConfiguration.configurationDefault()` (or with a
  Kotlin-module-aware `ObjectMapper`): a plain `JacksonMappingProvider()` cannot deserialize the
  Kotlin data classes of the spec model.
- No REST endpoint to execute a transformation yet (`TransformCommand` exists in `sf-core`).
- `ConfigurationsDefault` and `BroadcastPort` are empty placeholders.
- No tests in `sf-core`, `sf-repository` or `sf-app`.
- Library is not yet set up for publishing (no `maven-publish`, no LICENSE).
