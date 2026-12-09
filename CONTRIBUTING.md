# Contributing

Thanks for helping with sf-json2json. This guide covers how to build the project, how branches
and pull requests flow, and what a change needs before it is merged. By taking part you agree to
follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## Getting started

Requirements: JDK 21+ and Git. Docker is only needed to run `sf-app` locally.

```bash
./gradlew build                                   # compile, test and check formatting
./gradlew :sf-json-transformer:test               # library tests only
./gradlew spotlessApply                           # format the code (ktfmt, kotlinlang style)
```

To run the service: `docker compose up -d` starts PostgreSQL, then `./gradlew :sf-app:bootRun`.

## Reporting issues

- **Bugs:** open an issue with the bug template. The fastest fix comes with a minimal spec, its
  input, the output you got and the output you expected.
- **Ideas:** open an issue with the feature template before writing a large change, so the
  approach can be agreed first.
- **Vulnerabilities:** never in a public issue; see [SECURITY.md](SECURITY.md).

## Branches (git flow)

| Branch                         | Created from | Pull request into        |
|--------------------------------|--------------|--------------------------|
| `feature/*`, `fix/*`, `test/*`, `docs/*`, `refactor/*`, `build/*`, `ci/*`, `chore/*`, `perf/*`, `style/*` | `develop` | `develop` |
| `release/x.y.z`                | `develop`    | `main`, then `develop`   |
| `hotfix/x.y.z`                 | `main`       | `main`, then `develop`   |

Start your work from an up-to-date `develop` and open the pull request against `develop`. Don't
base a pull request on another open one: wait for it to be merged, then branch again.

## Pull requests

- **One concern per pull request.** Small PRs are reviewed and merged faster.
- **Title** in [Conventional Commits](https://www.conventionalcommits.org/) form, e.g.
  `fix: keep indexes on single-wildcard mappings`; commit messages follow the same style.
- **Language:** code, comments, documentation, commit messages and pull requests are in English.
- **Description:** fill in the template (goal, how it was done, impact, points to review).
- **Checks:** every pull request runs **CI** (`./gradlew build`) and **PR rules** (branch flow
  and title format). Keep both green.

## What a change needs

- **Tests.** Every behaviour change ships with tests; a bug fix starts with a test that fails
  before the fix. Name tests after the case they check, e.g.
  `` `keeps sibling indexes when an account has no balance` ``.
- **The changelog** in [CHANGELOG.md](CHANGELOG.md): add a line under `## [Unreleased]`, in
  `Added`, `Changed`, `Removed` or `Fixed`, for anything users see, and mark a breaking change
  with **Breaking:**.
- **Formatting** with `./gradlew spotlessApply`; the build fails otherwise.
- **The simplest solution that works.** Reuse what the project already depends on (JsonPath,
  Jackson, the Kotlin stdlib) before adding code or dependencies, and extend through the
  existing seams (see [Extending the engine](#extending-the-engine)).
- **A deliberate public API.** In `sf-json-transformer`, only the types in
  `br.com.sf.json2json.transformer` are public; everything under `…transformer.internal` is
  `internal`. When you change the public API on purpose, run `./gradlew updateKotlinAbi` and
  commit the updated `api/*.api` dump.

New spec scenarios are especially welcome: add a JSON file with `description`, `input`, `spec`
and `expected` (or `expectedError`) to
`sf-json-transformer/src/test/resources/transforms/scenarios/` and it runs as a test.

## Extending the engine

[How it works](docs/how-it-works.md) shows the engine's parts and where each one lives.

- **A built-in operation** is one `Operator` entry in `OperatorRegistry.builtInOperators()`
  (`internal/operator`): its name, whether it takes an operand, the `ValueType` it works on and
  the operation. Validation, type checks and operand order come from that entry; `PREPEND`,
  `SUBTRACT_FROM` and `DIVIDE_INTO` are their twin `swapped()`. Numbers go through `Arithmetic`. The
  [`create-operation`](.claude/skills/create-operation/SKILL.md) guide lists every step, from
  the tests to the docs.
- **A built-in spec rule** is a `SpecRule` over the whole spec, or a `MappingRule` for one
  mapping at a time, added to `builtInRules` (`internal/validation/MappingRule.kt`). It reports
  `ValidationError`s with an `ErrorCode`; a new code needs its message in
  `jsonpath_transformer_resource_bundle.properties` (a test checks every code has one).
- **An operation or rule only your application needs** does not need a change here: add it with
  `JsonTransformer.builder().operator(...)` or `.rule(...)`, as
  [Extending](docs/library.md#extending) in the library guide shows.

## License

By contributing, you agree that your contributions are licensed under the
[Apache License, Version 2.0](LICENSE), the license of this project.
