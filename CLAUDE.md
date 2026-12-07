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

## Design principles

Apply these to every change, and say in the PR when one of them is knowingly bent.

- **KISS / less code.** Pick the simplest solution that covers the actual need. Don't add
  options, abstractions or extension points "for later" (YAGNI). A smaller diff that solves the
  problem beats a general one.
- **Reuse before writing.** Before writing a helper, check what the project already ships and use
  it:
  - JsonPath (filters, functions, `Option.AS_PATH_LIST`, `DocumentContext.set/put`) for anything
    about reading or writing paths;
  - Jackson (`ObjectMapper`, modules) for (de)serialization;
  - the Kotlin stdlib (collections, `runCatching`, `buildList`…) for plain data handling;
  - Spring / R2DBC / coroutines in `sf-app` and `sf-repository`;
  - kotlin-logging for logs and JUnit 5 for tests.

  Add a new dependency only when nothing in `gradle/libs.versions.toml` covers the need, and
  explain why in the PR.
- **Clean Code.** Intention-revealing names, small functions that do one thing, no dead or
  commented-out code, no magic values (name them), errors raised as the library's own exceptions
  with messages from the resource bundle. Comments explain *why*, not *what*.
- **SOLID.**
  - *Single responsibility:* a class has one reason to change. Parsing, validation, extraction
    and writing already live in separate services; keep it that way.
  - *Open/closed:* extend through the existing seams, e.g. a new operation is a new `Operation`
    registered in `OperationFactory`, and a new spec rule is a new `SpecValidationRule`. Don't
    grow a `when` in the executor.
  - *Liskov / interface segregation:* keep interfaces small (`UnaryOperation`,
    `BinaryOperation`); implementations must honour the contract, not throw for "unsupported".
  - *Dependency inversion:* depend on `sf-core` ports and interfaces; inject collaborators
    through constructors with defaults, as `JsonPathTransformationProvider` does.
- **Tested by default.** Every behaviour change ships with tests that prove it works. A bug fix
  starts with a test that fails before the fix. Prefer testing through the public API
  (`JsonPathTransformationProvider` / `JsonEntityTransformer`), and add focused unit tests only
  for tricky internals (e.g. `PathManipulationService`).

## Code organization

- Keep files and functions small enough to read in one go. As a rule of thumb, rethink a
  file past ~300 lines or a function past ~40 lines (tests included).
- Split by **domain, structure or purpose**: one class per responsibility, one test class per
  behaviour area (e.g. wildcards, operations, validation), shared test helpers in a `support`
  package. Do **not** split artificially (`Part1`/`Part2`, by line count, helpers moved away from
  their only caller): if a piece has a single purpose, it stays together.
- Prefer extracting a well-named helper or a small class over long `when`/`if` chains or deeply
  nested lambdas.

## Tests

- JUnit 5 with backtick names. A test name **describes the case**: what is mapped and what is
  expected, e.g. `` `keeps sibling indexes when an account has no balance` ``.
- **Never reference case codes** (`A1`, `B3a`, `C8`, ticket ids…) in test names,
  `@DisplayName`s or comments: a failing test must be understandable on its own. The same goes
  for commit messages and PR descriptions: describe the scenario instead of citing a code.
- Group related cases in a class named after the behaviour area (`WildcardFlatteningTest`,
  `ArithmeticOperationTest`), not after a numbering scheme.
- Derive expected values from fixtures when the data is generated (see
  `sf-json-transformer/scripts/generate_deep_bank.py`), instead of hard-coding long lists.

## Changelog

`CHANGELOG.md` follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

- Every PR that changes behaviour, the public API, the build or the tests adds one line per
  change under `## [Unreleased]`, in the right section: `Added`, `Changed`, `Deprecated`,
  `Removed`, `Fixed`, `Security`.
- Write for library users: what changed and why it matters, not how it was coded. Mark breaking
  or default-behaviour changes with **Breaking:** and say how to keep the old behaviour.
- End each line with the PR link, e.g. `([#15](https://github.com/samuelfreitasdev/sf-json-2-json/pull/15))`.
- On release, rename `[Unreleased]` to the version and date and start a new empty `[Unreleased]`.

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
