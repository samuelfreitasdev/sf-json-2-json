# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project
will adhere to [Semantic Versioning](https://semver.org/spec/v2.0.0.html) once it is published.

## [Unreleased]

### Added

- Tests for the `sf-repository` adapter against PostgreSQL: versioning on update, the active
  version, search by name and paging, deletion, duplicate and missing names, and the spec model
  stored in the JSON column.
- KDoc on every public class and function of `sf-core` and `sf-json-transformer`, and the javadoc
  jar now holds it, rendered by Dokka; it was empty before
  ([#51](https://github.com/samuelfreitasdev/sf-json-2-json/pull/51)).
- Tests for the `sf-core` model: the spec JSON (every field, the optional ones, lookup values of
  any type) maps to the model and back, a trace serializes as the API returns it, and every
  operator has a known value type ([#49](https://github.com/samuelfreitasdev/sf-json-2-json/pull/49)).
- Lookup tables translate into any JSON value (a number, a boolean, an object or a list), not just
  text, and match number and boolean sources by their text (`1` matches the key `"1"`); before, a
  numeric source was never translated ([#47](https://github.com/samuelfreitasdev/sf-json-2-json/pull/47)).
- The library is ready for Maven Central: `sf-core` and `sf-json-transformer` build sources and
  javadoc jars, signed artifacts and a complete POM, and a `Publish` workflow releases them on a
  `vx.y.z` tag once the repository is public. The version is `1.0.0-SNAPSHOT`
  ([#42](https://github.com/samuelfreitasdev/sf-json-2-json/pull/42)).

- Debugger highlighting: an Off / Hover / Click switch (off by default) shows, for the path
  mapping under the mouse or the one clicked, the input values it read, the operands it used and
  the output values it wrote, with a count in the Spec header; Esc clears a pinned mapping. While
  it is on, runs go through `/api/transform/trace` ([#41](https://github.com/samuelfreitasdev/sf-json-2-json/pull/41)).
- Transformation trace: `JsonEntityTransformer.trace` (and `POST /api/transform/trace`) returns
  the output plus, for each mapping by its index, the input paths it read and the output paths it
  wrote, normalized as `$['a'][0]['b']`; a mapping that matched nothing has no writes. The output
  is the same as `transform`'s. **Breaking** for other implementations of
  `EntityTransformerApi`, which need to add `trace` ([#40](https://github.com/samuelfreitasdev/sf-json-2-json/pull/40)).
- Redesigned web client: the Debugger shows input, spec and output side by side in resizable
  panes with a JSON editor (highlighting, folding, inline parse errors, format and copy), runs on
  Cmd/Ctrl+Enter or automatically while typing, and keeps the draft across pages; a new app shell
  with a collapsible sidebar and light/dark themes; styles now compile with Tailwind CSS 4
  ([#38](https://github.com/samuelfreitasdev/sf-json-2-json/pull/38)).
- The web client talks to the API instead of `localStorage` and a browser-side stand-in: a
  **Debugger** page runs a draft spec on an input with the real engine, the editor saves each
  change as a new version and lists the history, and the docs page describes the real spec
  format. Gradle builds it with a downloaded Node.js and `sf-app` serves it, so `bootRun` opens
  the UI at `http://localhost:8080` ([#36](https://github.com/samuelfreitasdev/sf-json-2-json/pull/36)).
- Transform endpoints in the API: `POST /api/transform` runs a draft spec (`specification` +
  `input`) without saving it, and `POST /api/specification/{name}/transform` runs the active
  version of a saved spec on the request body. An invalid spec or a mapping that fails answers 400
  with the library's message ([#35](https://github.com/samuelfreitasdev/sf-json-2-json/pull/35)).
- Git flow (`main`, `develop`, work, `release/` and `hotfix/` branches) and two PR checks:
  **CI** runs `./gradlew build` on JDK 21, **PR rules** checks the branch flow and the
  Conventional Commits title ([#30](https://github.com/samuelfreitasdev/sf-json-2-json/pull/30)).
- Apache License 2.0, a project README with a verified example, contributing guide, code of
  conduct, security policy, and issue and pull request templates
  ([#31](https://github.com/samuelfreitasdev/sf-json-2-json/pull/31)).
- Scenario tests that run whole specs combining many mappings and operations against an
  expected output or error; a new case is a new JSON file under
  `src/test/resources/transforms/scenarios` ([#29](https://github.com/samuelfreitasdev/sf-json-2-json/pull/29)).
- An operand path with wildcards in `additionalTransform.sourcePath` is read at the indexes of
  each source element: `$.a[*].b[*].price` times `$.a[*].b[*].qty` multiplies the fields of the
  same item, and `$.a[*].rate` uses the rate of the item's parent. Before, the operand was read
  as a whole list and the operation failed
  ([#28](https://github.com/samuelfreitasdev/sf-json-2-json/pull/28)).
- **Breaking:** an explicit `null` in the source is written to the target by default.
  `NullValuePolicy.OMIT` on `JsonPathTransformationProvider` keeps the old behaviour of skipping
  it ([#15](https://github.com/samuelfreitasdev/sf-json-2-json/pull/15)).
- Deep-scan (`$..x`) and filter sources can be written to a target with one wildcard, as a flat
  list ([#14](https://github.com/samuelfreitasdev/sf-json-2-json/pull/14)).
- Transformation tests over five or more levels of nesting, with a generated `deep_bank.json`
  fixture of about 2,700 accounts, grouped by behaviour area
  ([#10](https://github.com/samuelfreitasdev/sf-json-2-json/pull/10),
  [#11](https://github.com/samuelfreitasdev/sf-json-2-json/pull/11),
  [#18](https://github.com/samuelfreitasdev/sf-json-2-json/pull/18)).
- Design principles, code-size, test-naming and changelog conventions in `CLAUDE.md`, module
  `CLAUDE.md` files, a `create-operation` skill and a hook that formats Kotlin files
  ([#19](https://github.com/samuelfreitasdev/sf-json-2-json/pull/19),
  [#20](https://github.com/samuelfreitasdev/sf-json-2-json/pull/20),
  [#26](https://github.com/samuelfreitasdev/sf-json-2-json/pull/26)).
- Mappings with wildcards on several levels (e.g. `$[*].agency.ids[*]` → `$.agency[*].codes[*]`):
  a target with the same number of wildcards keeps every index, a target with fewer wildcards
  merges the innermost levels into one list per parent
  ([#6](https://github.com/samuelfreitasdev/sf-json-2-json/pull/6)).
- Gradle wrapper jar committed, so the project builds with `./gradlew` out of the box
  ([#2](https://github.com/samuelfreitasdev/sf-json-2-json/pull/2)).
- `CLAUDE.md` with architecture, build commands and conventions
  ([#8](https://github.com/samuelfreitasdev/sf-json-2-json/pull/8)).

### Changed

- The published modules only depend on what they use: `sf-core` on the Kotlin stdlib, and
  `sf-json-transformer` adds Jackson 2, JsonPath and kotlin-logging. Before, both brought
  kotlinx-coroutines (with its Reactor integration) and kotlin-reflect into their users' runtime
  ([#48](https://github.com/samuelfreitasdev/sf-json-2-json/pull/48)).
- **Breaking:** the spec model in `sf-core` is read-only and simpler: `LookupTable` is
  `LookupTable(tableName, tableData: Map<String, Any?>)` (was `LookupTable(TableData, tableName)`;
  `TableData` is removed), `PathMapping.additionalTransform` is a `val`,
  `AllowedOperation.type` is non-null and the unused `AllowedOperation.allowedOperations` is
  removed. The JSON format of a spec does not change ([#47](https://github.com/samuelfreitasdev/sf-json-2-json/pull/47)).
- **Breaking:** `sf-core` holds only the library's model and the `EntityTransformerApi` port.
  The app's domain (`Specification`, `SpecificationSummary`, `SpecificationPort` and the
  specification exceptions) moved to a new, unpublished `sf-domain` module, in package
  `br.com.sf.json2json.domain`. The unused `*SpecCommand`/`TransformCommand` messages and
  `ResourcesUtil` were removed, and `sf-core` no longer brings `kotlinx-coroutines-core` and
  `jcl-over-slf4j` ([#46](https://github.com/samuelfreitasdev/sf-json-2-json/pull/46)).
- **Breaking:** the library's internals (`components/` and `utils/`: services, operations,
  validators) are now `internal`, so only the entry points, the model and the exceptions are
  public; `JsonPathTransformationProvider`'s public constructor takes only a `NullValuePolicy`, and
  `JsonPathTransformationSpec` comes from `provider.spec(...)`. Both public constructors work from
  Java (`@JvmOverloads`). The public API is recorded in `api/*.api` and checked by the build
  ([#45](https://github.com/samuelfreitasdev/sf-json-2-json/pull/45)).
- The Maven group is now `io.github.samuelfreitasdev` (was `com.sf`), and `sf-json-transformer`
  exposes `sf-core` as an `api` dependency, so the spec model comes with the library. **Breaking**
  for builds that used `com.sf` from `mavenLocal`: switch to the new group. The unused Gradle
  release plugin, which required a `master` branch, was removed
  ([#42](https://github.com/samuelfreitasdev/sf-json-2-json/pull/42)).
- **Breaking:** `EntityTransformerApi` has a `validate(spec)` method to check a spec without an
  input; other implementations of the port need to add it ([#37](https://github.com/samuelfreitasdev/sf-json-2-json/pull/37)).
- **Breaking:** `EntityTransformerApi.transform` takes the input as `Any` (a `Map` or a `List`),
  so a document whose root is an array can go through the facade. Kotlin callers passing a `Map`
  only need to recompile ([#33](https://github.com/samuelfreitasdev/sf-json-2-json/pull/33)).
- **Breaking:** `JsonEntityTransformer` throws the library's own errors
  (`TransformationSpecValidationException`, `TransformationException`) instead of wrapping them in
  a `RuntimeException`, and accepts an empty input. Code that caught `RuntimeException` and read
  its `cause` should catch those types instead
  ([#33](https://github.com/samuelfreitasdev/sf-json-2-json/pull/33)).
- A spec validation error lists one problem per line as `CODE: description`, without the
  `errorCode=… : description=…` wrapping ([#33](https://github.com/samuelfreitasdev/sf-json-2-json/pull/33)).
- `sf-json-transformer` is part of the Gradle build again and depends on Jackson 2.x, which
  JsonPath requires ([#3](https://github.com/samuelfreitasdev/sf-json-2-json/pull/3)).
- Code formatted with Spotless/ktfmt ([#4](https://github.com/samuelfreitasdev/sf-json-2-json/pull/4)).
- Transformation tests rewritten against bank-account fixtures
  ([#7](https://github.com/samuelfreitasdev/sf-json-2-json/pull/7)).

### Removed

- **Breaking:** `UnsupportedWildcardPathException` (never thrown), `JsonPathTargetException`
  (see Fixed), and the empty `ConfigurationsDefault` and `BroadcastPort`
  ([#45](https://github.com/samuelfreitasdev/sf-json-2-json/pull/45)).

### Fixed

- `sf-repository` declares Jackson's Kotlin module, which its JSON column converters need to
  read the spec model; it only worked when the app brought the module along.
- The wrong-type error of a unary operator named its internal kind as the expected type: `NOT` on a
  number said "expected 'unary_boolean'"; it now says "expected 'boolean'", and the date
  conversions say "expected 'string or numeric'"
  ([#50](https://github.com/samuelfreitasdev/sf-json-2-json/pull/50)).
- Writing a target below a value that is not an object (e.g. `$.customer.ids` when `customer` is a
  text) raised the internal `JsonPathTargetException`; it is now a `TransformationException`
  ([#45](https://github.com/samuelfreitasdev/sf-json-2-json/pull/45)).
- The error for an operator applied to a value of the wrong type had the two types swapped
  ("expected 'string' but found 'numeric'" for `MUL` on a text); it now names the type the
  operator expects, then the type it got ([#44](https://github.com/samuelfreitasdev/sf-json-2-json/pull/44)).
- A source function with nothing to work on (`$.sum(...)` over an empty or missing list,
  `first()` of an empty list) is skipped like a source that matches nothing, instead of failing
  with a raw JsonPath error (an HTTP 500 in the API). Any other JsonPath error while reading a
  source, such as an unknown function, is a `TransformationException` naming the path
  ([#39](https://github.com/samuelfreitasdev/sf-json-2-json/pull/39)).
- The API rejects an invalid specification on create and update with a 400 and the library's
  message, instead of saving it and failing only when it runs; nothing is saved
  ([#37](https://github.com/samuelfreitasdev/sf-json-2-json/pull/37)).
- **Breaking:** dividing whole numbers keeps the fraction: `250` `RHS_DIV` `4` is `62.5`, not
  `62`. An exact division stays whole (`10 / 2` is `5`). JSON does not tell `250` from `250.0`, so
  the result no longer depends on how the client wrote the number
  ([#34](https://github.com/samuelfreitasdev/sf-json-2-json/pull/34)).
- `JsonEntityTransformer` writes an explicit `null` from the input, as the provider already did:
  the facade dropped it while serializing the input
  ([#33](https://github.com/samuelfreitasdev/sf-json-2-json/pull/33)).
- The API stores and versions specifications again: Flyway runs its migrations at startup, an
  update keeps the old version inactive and activates the next one, a missing name answers 404
  and a duplicate name 409, and a specification has an optional `description`. `bootRun` starts
  without invalid JVM flags and finds the root `compose.yaml`
  ([#32](https://github.com/samuelfreitasdev/sf-json-2-json/pull/32)).
- A mapping that references a lookup table is rejected at validation when the spec declares
  no lookup tables at all, instead of failing during the transformation ([#29](https://github.com/samuelfreitasdev/sf-json-2-json/pull/29)).
- A single-wildcard mapping (`$.a[*].n` → `$.r[*].n`) keeps each element at its source index
  when some elements lack the field, instead of shifting the next ones; operations and lookups
  apply to each element. Gaps in a list of values are `null` instead of `{}`
  ([#27](https://github.com/samuelfreitasdev/sf-json-2-json/pull/27)).
- Division by zero and other rejected operands raise `TransformationException` instead of
  leaking `IllegalArgumentException` ([#12](https://github.com/samuelfreitasdev/sf-json-2-json/pull/12)).
- A target with more wildcards than its source is rejected at validation instead of producing
  wrong output ([#13](https://github.com/samuelfreitasdev/sf-json-2-json/pull/13)).
- Object leaves under wildcards are copied instead of failing with `SOURCE_NOT_SCALAR`
  ([#16](https://github.com/samuelfreitasdev/sf-json-2-json/pull/16)).
- Target keys with spaces, dots or quotes (`$['a b']['c.d']`) are written correctly
  ([#17](https://github.com/samuelfreitasdev/sf-json-2-json/pull/17)).
- Specifications can be parsed again: the default configuration uses a Kotlin-aware
  `ObjectMapper`, so the spec data classes are deserialized
  ([#5](https://github.com/samuelfreitasdev/sf-json-2-json/pull/5),
  [#9](https://github.com/samuelfreitasdev/sf-json-2-json/pull/9)).
- Writing to a target no longer fails when the configuration does not suppress JsonPath
  exceptions ([#5](https://github.com/samuelfreitasdev/sf-json-2-json/pull/5)).
