# CLAUDE.md

Guidance for Claude Code when working in this repository. Module details live next to the code:
[`sf-json-transformer/CLAUDE.md`](sf-json-transformer/CLAUDE.md) and
[`sf-webcli/CLAUDE.md`](sf-webcli/CLAUDE.md).

## What this project is

**sf-json2json** is a Kotlin library that transforms one JSON document into another using
declarative **JSONPath** specifications (`source` path → `target` path, plus constants, lookups
and arithmetic/string/boolean/date operations). Around the library there is a Spring Boot
(WebFlux + R2DBC) service that stores and versions specifications in PostgreSQL, and a React web
client (`sf-webcli`) to edit and test specs.

The library (`sf-json-transformer`) is the core product; the app and web client are showcases.

## Modules

| Module                | Role                                                                                                  |
|-----------------------|-------------------------------------------------------------------------------------------------------|
| `buildSrc`            | Convention plugins: `app.base` (Kotlin JVM, Spotless/ktfmt, JUnit Platform) and `app.publish` (Maven Central). Modules declare coroutines, logging and reflection themselves, so the library's POM only lists what it uses.                |
| `sf-core`             | Published with the library: the transformation model (`MappingSpec`, `Mapping`, `Operation`, `ProcessorStep`, trace types) and the `EntityTransformerApi` port. |
| `sf-domain`           | The app's domain, not published: `Specification`, `SpecificationSummary`, the `SpecificationPort` port and its exceptions. |
| `sf-json-transformer` | The JSONPath transformation engine (implements `EntityTransformerApi`). Uses Jackson 3 through JsonPath's `Jackson3JsonProvider`/`Jackson3MappingProvider`. |
| `sf-repository`       | R2DBC adapter for `SpecificationPort` + Flyway migrations (`src/main/resources/db/migration`).        |
| `sf-app`              | Spring Boot 4 WebFlux app: `SpecificationController` (`/api/specification`), uses Jackson **3.x** (`tools.jackson`). |
| `sf-webcli`           | Vite + React + TypeScript UI, built by Gradle (Node downloaded by the node plugin) and served by `sf-app`. |
| `sf-benchmarks`       | JMH benchmarks of the engine, in Java; compiled by `build`, run on demand, never published.           |

Dependency direction: `sf-app` → `sf-repository` → `sf-domain` → `sf-core` ← `sf-json-transformer`.
`sf-app` plugs `sf-json-transformer` into the `EntityTransformerApi` port (`TransformerConfig`) and
exposes it at `POST /api/transform` (draft spec + input), `POST /api/transform/trace` (the same plus
what each mapping read and wrote) and `POST /api/specification/{name}/transform`.
Known gaps and planned work are tracked as GitHub issues, not in this file.
User documentation lives in [`docs/`](docs/); the README is the overview that links to it.

## Build & run

Requires JDK 21+ on the PATH (no Gradle toolchain is pinned; `.sdkmanrc` pins the Temurin 21 JDK used
locally, read by SDKMAN or mise). Whatever JDK runs the build, `app.base` compiles for Java 21 (bytecode and JDK API,
`-Xjdk-release=21`), so the published library runs on 21; don't raise it without a release note.
CI builds on 21 and 25, and the Docker image runs on 25. Always use the wrapper.

```bash
./gradlew build                                   # compile + tests + spotlessCheck
./gradlew compileKotlin compileTestKotlin         # fast compile check
./gradlew :sf-json-transformer:test               # library tests
./gradlew :sf-json-transformer:test --tests '*DeeplySetTest*'
./gradlew :sf-benchmarks:jmh                      # JMH benchmarks, about 2 minutes
./gradlew spotlessApply                           # format (ktfmt kotlinlang style)
docker compose up -d                              # PostgreSQL on :5432 (db sf-json-2-json)
./gradlew :sf-app:bootRun                         # run the API (also starts compose via spring-boot-docker-compose)
make up                                           # app + PostgreSQL in Docker, no JDK needed (`make` lists targets)
```

The `Makefile` wraps these commands; keep it in step with them. The `Dockerfile` builds the app
without tests (Testcontainers needs Docker inside the build), extracts the jar into layers and
trains the JVM's AOT cache in the runtime stage: the training run has no database, so it turns
Flyway off, and it runs as the `app` user. Don't put `-XX:+UseZGC` back: on Java 25 the AOT cache
keeps its objects only with G1, Serial or Parallel. In `compose.yaml` the `app` service
has the `app` profile, so `bootRun`'s compose support starts only `db`; never put the app in the
default profile, or `bootRun` starts a second app on :8080.

DB settings live in `gradle.properties` (`db.*`, `flyway.*`) and are injected into
`sf-app/src/main/resources/application.yml` via `@token@` replacement in `processResources`.
Flyway needs its own JDBC URL (`spring.flyway.url`) because the app connects through R2DBC.
`sf-app` tests start PostgreSQL with Testcontainers, so `./gradlew build` needs Docker.

A project hook (`.claude/settings.json`) runs `spotlessApply` when a turn ends with changed
Kotlin files, so formatting is not something to remember by hand.

## Conventions

- Kotlin, 4-space indent, ktfmt (kotlinlang style) through Spotless; `build` fails on format
  violations.
- Base package `br.com.sf.json2json`; the library model belongs in `sf-core`, the app's domain in
  `sf-domain`, and both stay free of Spring/Jackson/JsonPath. Only library types go in `sf-core`:
  it is published, and its public API is checked.
- Hexagonal style: the storage port in `sf-domain` (`domain/ports`), its adapter in `sf-repository`;
  the transformer port in `sf-core`, implemented by `sf-json-transformer`.
- App layer uses coroutines (`suspend` controller/service/port methods).
- One Jackson major version, **3.x** (`tools.jackson`), in the library and the app. Only
  `jackson-annotations` keeps the `com.fasterxml.jackson.annotation` package, as Jackson 3 does.
- Dependency versions are centralized in `gradle/libs.versions.toml`; add new libs there. In
  `sf-app`, Spring Boot's dependency management sets the versions it knows (Jackson included), so
  a version in the catalog does not win there; the published modules use the catalog's. The
  Flyway Gradle plugin follows the Flyway that Boot manages.
- Language: everything in the repository and on GitHub is in **English**: code, comments, KDoc,
  tests, documentation, `CLAUDE.md`, `CHANGELOG.md`, commit messages, and PR titles and
  descriptions.

## Design principles

Say in the PR when one of these is knowingly bent.

- **Less code (KISS, YAGNI).** The smallest change that covers the actual need; no options or
  extension points "for later".
- **Reuse before writing.** JsonPath for reading/writing paths (filters, functions,
  `Option.AS_PATH_LIST`, `DocumentContext.set/put`), Jackson for (de)serialization, the Kotlin
  stdlib for data handling, Spring/R2DBC in the app, kotlin-logging, JUnit 5. A new dependency
  needs a reason in the PR.
- **Extend through the existing seams (SOLID).**
  - New operation → a new `Operator` in `OperatorRegistry` (follow the `create-operation` skill
    in `.claude/skills/`). Don't grow a `when` in an executor.
  - New spec rule → a new `SpecRule` (or `MappingRule`) in `builtInRules`.
  - New whole-document step → a new `Processor` in `builtInProcessors`.
  - Parsing, validation, extraction and writing stay in their own services.
  - Collaborators are injected through constructors with defaults. When they are internal
    types, they are built inside the public entry point from its public options, as
    `JsonTransformer` does with its `Builder`.
- **Public API is deliberate.** In the published modules (`sf-core`, `sf-json-transformer`) only
  the entry points, the model, the exceptions and the extension types (`Operator`, `ValueType`,
  `Processor`, `SpecRule`) are public; everything else is `internal`. The
  public API is recorded in `<module>/api/<module>.api`, and `./gradlew build` fails when it
  changes: if the change is intended, run `./gradlew updateKotlinAbi` and commit the dump.
- **Errors** are the library's own exceptions, with messages from the resource bundle.
- **Tested by default.** Every behaviour change ships with tests; a bug fix starts with a test
  that fails before the fix. Prefer the public API (`JsonTransformer` /
  `CompiledSpec`); unit-test internals only when they are tricky.

## Code organization

- Rethink a file past ~300 lines or a function past ~40 lines (tests included).
- Split by **domain, structure or purpose**: one class per responsibility, one test class per
  behaviour area, shared test helpers in a `support` package. Never split artificially
  (`Part1`/`Part2`, by line count, a helper moved away from its only caller).

## Tests

- JUnit 5 with backtick names that **describe the case**: what is mapped and what is expected,
  e.g. `` `keeps sibling indexes when an account has no balance` ``.
- **Never reference case codes** (`A1`, `C8`, ticket ids…) in test names, `@DisplayName`s,
  comments, commits or PRs: describe the scenario instead.
- Name test classes after the behaviour area (`WildcardFlatteningTest`, `ArithmeticOperationTest`).

## Changelog

`CHANGELOG.md` follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

- `## [Unreleased]` lists what changed since the last release, for library users, under the
  usual sections (`Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, `Security`). Mark a
  change that breaks users with **Breaking:**. 1.0.0 was the first release; its section lists
  everything the project did then.
- A PR that only refactors, fixes behaviour the changelog already describes, or touches tests or
  the build without changing what users get adds nothing.
- End a line added by a PR with its link, e.g.
  `([#15](https://github.com/samuelfreitasdev/sf-json-2-json/pull/15))`.
- On release, rename `[Unreleased]` to the version and date, start a new empty one, and update
  the compare links at the bottom of the file.

## Pull requests

- **Small PRs**, one concern each. Commit messages and PR titles follow Conventional Commits
  (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `build:`, `ci:`, `chore:`).
- The description, in English, has four sections: **Goal**, **How it was done**, **Impact**,
  **Points to review**.
- **Never stack PRs** on other work branches: a PR merged into a branch that has already been
  merged never reaches `develop`, even though GitHub shows it as merged. When a change needs
  another open PR, wait for it to merge, then branch from the updated base.
- Every PR runs two checks (`.github/workflows/`): **CI** (`./gradlew build` on JDK 21, the required one, and on JDK 25) and
  **PR rules** (branch flow below and the title format). Both must be green to merge.

## Git flow

| Branch                                        | Created from | Merges into          |
|-----------------------------------------------|--------------|----------------------|
| `main` – released code, one tag per release   | —            | —                    |
| `develop` – integration of the next release   | `main`       | —                    |
| `feature/*`, `fix/*`, `test/*`, `docs/*`, `refactor/*`, `build/*`, `ci/*`, `chore/*`, `perf/*`, `style/*` | `develop` | `develop` |
| `dependabot/*` – weekly dependency updates (`.github/dependabot.yml`) | `develop` | `develop` |
| `release/x.y.z`                               | `develop`    | `main`, then `develop` |
| `hotfix/x.y.z`                                | `main`       | `main`, then `develop` |

- Day-to-day work branches from `develop` and opens its PR against `develop`. Never open a work
  branch PR against `main`.
- **Release:** branch `release/x.y.z` from `develop`; only `fix/*` and `docs/*` PRs go into it
  (`version=x.y.z` in `gradle.properties`, changelog: rename `[Unreleased]` to `[x.y.z] - date`).
  Merge it into `main`, tag `vx.y.z` on `main`, then merge `release/x.y.z` back into `develop` and
  bump `develop` to the next `-SNAPSHOT`.

## Publishing

- `sf-core` and `sf-json-transformer` apply the `app.publish` convention plugin (vanniktech
  `maven-publish`: sources jar, javadoc jar rendered from KDoc by Dokka, signing, POM) under
  group `br.com.samuelfreitas.json2json`, under the namespace `br.com.samuelfreitas` (verified
  through its domain); the app modules are not published.
- `./gradlew publishToMavenLocal` works for `-SNAPSHOT` versions; a release version needs a
  signing key, as Maven Central requires.
- The `Publish` workflow runs only when started by hand: its `v*.*.*` tag trigger is disabled
  for now, so tagging a release on `main` publishes nothing. It checks the tag matches
  `version`. It needs the Central and signing secrets listed in the workflow, and the group must
  be a namespace verified in the Central Portal account those secrets belong to. The repository
  is public; the job is skipped only if it is made private again.
- **Hotfix:** branch `hotfix/x.y.z` from `main`, fix with a test, merge into `main`, tag, then
  merge back into `develop`.

## Definition of done

1. Tests for the change exist and pass: `./gradlew build` is green (it includes `spotlessCheck`).
2. `CHANGELOG.md` describes the change, when users get something new or different.
3. `CLAUDE.md` (root or module) updated if a convention, command or gotcha changed.
4. The user docs in `docs/` (and the README) updated when the change is visible to users: the spec
   format, an operation, the API, the web UI or how to run the project.
