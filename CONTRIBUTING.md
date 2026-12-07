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
- **The changelog** in [CHANGELOG.md](CHANGELOG.md): until 1.0.0, `## [Unreleased]` describes
  what the project does today, so add a line for a new feature and rewrite or delete the line of
  a feature you change or remove.
- **Formatting** with `./gradlew spotlessApply`; the build fails otherwise.
- **The simplest solution that works.** Reuse what the project already depends on (JsonPath,
  Jackson, the Kotlin stdlib) before adding code or dependencies, and extend through the
  existing seams: a new operation is a new `Operator` in `OperatorRegistry`, a new spec
  rule is a new `SpecRule` (or `MappingRule`) in `SpecRule.builtIn`.

New spec scenarios are especially welcome: add a JSON file with `description`, `input`, `spec`
and `expected` (or `expectedError`) to
`sf-json-transformer/src/test/resources/transforms/scenarios/` and it runs as a test.

## License

By contributing, you agree that your contributions are licensed under the
[Apache License, Version 2.0](LICENSE), the license of this project.
