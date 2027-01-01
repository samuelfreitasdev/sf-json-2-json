# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- A mapping can apply several operations in order with `operations`, in place of `operation`
  ([#150](https://github.com/samuelfreitasdev/sf-json-2-json/pull/150))

### Changed

- Wildcard paths over lists inside lists allocate less and run faster: the segments of the first
  1,024 indexes are shared
  ([#148](https://github.com/samuelfreitasdev/sf-json-2-json/pull/148))
- The service sends its JSON responses without indentation, so large ones are smaller; the
  Debugger's **Compact response** switch, or `compact=false` on `/api/transform` and
  `/api/transform/trace`, brings the indented form back
  ([#147](https://github.com/samuelfreitasdev/sf-json-2-json/pull/147))
- The service reads simple wildcard paths directly by default; the Debugger's **Direct paths**
  switch, or `directPaths=false`, reads them with JsonPath
  ([#147](https://github.com/samuelfreitasdev/sf-json-2-json/pull/147))
- A `Map` or `List` input is copied only where the mappings read it, so a spec that reads a small
  part of its input runs faster and allocates less; paths with deep scans, filters or functions,
  and specs with pre-processors, still copy all of it
  ([#145](https://github.com/samuelfreitasdev/sf-json-2-json/pull/145))
- Wildcard mappings allocate less and run faster: the elements share one mapping, and their
  target paths are no longer written as text unless needed
  ([#143](https://github.com/samuelfreitasdev/sf-json-2-json/pull/143))
- Wildcard mappings over inputs with many explicit `null`s run faster: each one is read once
  ([#134](https://github.com/samuelfreitasdev/sf-json-2-json/pull/134))
- Wildcard mappings with an operand path run faster: its values are read once for all elements
  ([#133](https://github.com/samuelfreitasdev/sf-json-2-json/pull/133))
- A compiled spec compiles the paths of each mapping once, so mappings without wildcards run
  faster
  ([#132](https://github.com/samuelfreitasdev/sf-json-2-json/pull/132))
- The service compiles a saved specification once and reuses it until a new version is saved,
  instead of compiling it on every request
  ([#131](https://github.com/samuelfreitasdev/sf-json-2-json/pull/131))

### Added

- An (i) icon beside the described actions of the web UI says what each does, on hover, focus or
  click
  ([#149](https://github.com/samuelfreitasdev/sf-json-2-json/pull/149))
- The controls of the Debugger describe themselves on hover ([#142](https://github.com/samuelfreitasdev/sf-json-2-json/pull/142))
- `MAX_BODY_SIZE` sets the largest request body the service accepts, still 256 KB by default
  ([#137](https://github.com/samuelfreitasdev/sf-json-2-json/pull/137))
- `DefaultJsonPathConfiguration.exactNumberModule()`, a Jackson module that makes your own mapper
  read numbers without losing digits
  ([#130](https://github.com/samuelfreitasdev/sf-json-2-json/pull/130))

### Fixed

- The REST service keeps every digit of the decimals in request bodies and saved specifications
  ([#130](https://github.com/samuelfreitasdev/sf-json-2-json/pull/130))

- Decimals in JSON text passed to the library keep every digit: one that a `Double` cannot hold, such as
  `12345678901234567.89` or `1e400`, is now read as a `BigDecimal` instead of being rounded or
  becoming `Infinity`
  ([#129](https://github.com/samuelfreitasdev/sf-json-2-json/pull/129))

## [3.2.2] - 2026-12-11

### Fixed

- The web UI's Editor form no longer shows a stray "0" under its mappings when a spec has empty
  processor lists ([#101](https://github.com/samuelfreitasdev/sf-json-2-json/pull/101))

## [3.2.1] - 2026-12-10

### Fixed

- The web UI's pane headers keep their buttons whole in a narrow pane: the hint shortens first,
  so the Expected pane's **Use output** is no longer cut off
  ([#97](https://github.com/samuelfreitasdev/sf-json-2-json/pull/97))

## [3.2.0] - 2026-12-10

### Added

- The web UI's Debugger can collapse its input, spec and output panes, and close the Expected,
  Mappings and Performance panes from their own headers
  ([#91](https://github.com/samuelfreitasdev/sf-json-2-json/pull/91))

## [3.1.0] - 2026-12-10

### Added

- `JsonTransformer.operators` and `JsonTransformer.processors` list what a spec can name, the
  added ones included; the API serves them at `GET /api/operators` and `GET /api/processors`
  ([#86](https://github.com/samuelfreitasdev/sf-json-2-json/pull/86))
- The web UI's Editor has a form for the mappings, next to the JSON: one row per mapping with
  its source or constant, target, operation and lookup
  ([#87](https://github.com/samuelfreitasdev/sf-json-2-json/pull/87))

## [3.0.0] - 2026-12-10

### Added

- The Debugger shows how long its runs take: the engine's time, the round trip and what is left
  for the network and JSON, as median, p95 and minimum over the runs of the current spec and
  input, the response size, a chart of the last 40 runs, and **Run 20×** for steadier figures.
  `/api/transform` and `/api/transform/trace` tell the engine's time in a `Server-Timing` header
  ([#74](https://github.com/samuelfreitasdev/sf-json-2-json/pull/74))
- Errors say which mapping they come from: `ValidationError.mapping` and
  `TransformationException.mapping` hold the index of the mapping in `mappings` (null when the
  problem is not in one, such as a badly named lookup table or a failing processor). The API
  sends it as `mapping` in its problems, and the Debugger marks those mappings in the spec
  ([#75](https://github.com/samuelfreitasdev/sf-json-2-json/pull/75))
- **Add examples** on the Specs page saves the Debugger's examples as specs. Debugging a saved
  spec fills in an input: the one last written for it in the Debugger, or the input of the
  example it was saved from
  ([#76](https://github.com/samuelfreitasdev/sf-json-2-json/pull/76))
- The Debugger compares the output with an expected one (**Expected**): it counts and marks the
  values that changed, are missing or were not expected. Examples fill in their expected output
  ([#77](https://github.com/samuelfreitasdev/sf-json-2-json/pull/77))
- The Debugger lists the spec's mappings with what each read and wrote, and flags the ones that
  wrote nothing; pointing at an output value highlights the mapping that wrote it
  ([#78](https://github.com/samuelfreitasdev/sf-json-2-json/pull/78))
- The Debugger's performance panel pins a baseline and compares later runs with it, so a change to
  the spec shows how much faster or slower it made the run
  ([#79](https://github.com/samuelfreitasdev/sf-json-2-json/pull/79))

### Changed

- The web UI loads faster: the Specs list no longer downloads the JSON editor and the examples,
  which load with the first page that uses them (the first download drops from about 1 MB to
  430 KB) ([#81](https://github.com/samuelfreitasdev/sf-json-2-json/pull/81))
- **Breaking:** the spec uses standard names. `pathMappings` is `mappings`, and a mapping's
  `lookupTable` is `lookup`, as in MapStruct's `@Mapping`. `lookupTables`, a list of
  `{"tableName", "tableData"}`, is `lookups`: an object with each table under its name
  (`"lookups": { "statuses": { "P": "PAID" } }`). Stored specs are rewritten by a database
  migration ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- **Breaking:** in the library, `TransformationModel` is `MappingSpec`, `PathMapping` is
  `Mapping`, `ProcessorCall` is `ProcessorStep`, and `LookupTable` is gone: `MappingSpec.lookups`
  is a map from name to table. The error codes `UNKNOWN_LOOKUP_TABLE`, `INVALID_TABLE_NAME` and
  `TABLE_NAME_TOO_LONG` are `UNKNOWN_LOOKUP`, `INVALID_LOOKUP_NAME` and `LOOKUP_NAME_TOO_LONG`;
  `MISSING_TABLE_NAME` and `DUPLICATE_TABLE_NAME` are gone ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- A spec read from text that gives the same name twice in one object (a lookup defined twice, for
  one) is rejected as unreadable instead of keeping the last one; the app answers any request whose
  JSON does so with `400 Bad Request`
  ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- A spec with a field the format does not know, such as one still in the format before this
  release or a misspelled `lookup`, is rejected as unreadable (`SPEC_NOT_READABLE`) instead of
  being ignored; the app answers `400 Bad Request` to any request body with an unknown field
  ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- The app answers every error with an RFC 9457 problem, including a body that is not JSON or
  misses a field. A spec name must not be blank, start or end with a space, or be longer than 100
  characters, and a page `size` must be between 1 and 100; both are `400 Bad Request`
  ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- Transformations that write many values run about 3 times faster, and several documents
  transformed at once on different threads no longer wait on each other: the values are written
  straight into the output instead of through JsonPath's shared path cache
  ([#70](https://github.com/samuelfreitasdev/sf-json-2-json/pull/70))
- Mappings with wildcards run several times faster again (about 7 times on a large document with
  deep lists, 2.5 times on a small one with many mappings): each element's value is read with all
  the others in one pass, and its source and target paths are no longer compiled again for each
  element ([#73](https://github.com/samuelfreitasdev/sf-json-2-json/pull/73))

### Fixed

- Specs saved by the app in Docker no longer show as saved in the future in the web UI: the API
  sends `createdAt` as a UTC instant (`...Z`) instead of the server's local time with no zone
  ([#82](https://github.com/samuelfreitasdev/sf-json-2-json/pull/82))
- A target at the root (`$`) or at a list index (`$[0]`, `$[*].n`) is a validation error
  (`TARGET_OUTSIDE_OBJECT`) instead of an internal error while transforming, and an operand path
  with more wildcards than its source is one too (`OPERAND_HAS_MORE_WILDCARDS`)
  ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- `REMOVE` refuses the root (`$`) when the spec is validated instead of failing with an internal
  error ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- A target key written in double quotes (`$["a b"]`), or with an escaped apostrophe or backslash,
  is written instead of silently dropped, and spaces inside the keys of a wildcard path are kept;
  the Debugger highlights double-quoted targets too
  ([#67](https://github.com/samuelfreitasdev/sf-json-2-json/pull/67))
- A field written into a list element that an earlier mapping left as a `null` gap
  (`$.out[1]`, then `$.out[0].name`) is written instead of silently dropped, and a target with
  consecutive indexes (`$.grid[1][2].v`) creates the inner lists instead of failing
  ([#70](https://github.com/samuelfreitasdev/sf-json-2-json/pull/70))
- The app runs transformations on a worker thread instead of the web server's event loop, so a
  large input no longer holds up the other requests while it is transformed
  ([#71](https://github.com/samuelfreitasdev/sf-json-2-json/pull/71))
- A wildcard source with an apostrophe in a key (`$.l[*]["it's"]`) is read instead of failing
  with an internal JsonPath error, and one with a backslash in a key (`$.l[*]['a\\b']`) is read
  instead of silently dropped, in transformations and in traces alike
  ([#73](https://github.com/samuelfreitasdev/sf-json-2-json/pull/73))

## [2.0.0] - 2026-12-09

### Added

- Pre- and post-processors: a spec's `preProcessors` change the whole input before the mappings
  read it, and its `postProcessors` change the output after they write it. Built in: `UNWRAP`
  (the value at a path becomes the document), `REMOVE` (delete what paths match) and
  `REMOVE_NULLS`. An application adds its own with `JsonTransformer.builder().processor(...)`
  and the new `Processor` type. Unknown processors and refused `args` are validation errors
  (`UNKNOWN_PROCESSOR`, `INVALID_PROCESSOR_ARGS`), and a failing processor fails the
  transformation (`PROCESSOR_FAILED`). The trace returns the pre-processed input, and the
  Debugger shows it in a **Processed** view, where the highlights point
  ([#63](https://github.com/samuelfreitasdev/sf-json-2-json/pull/63)).

### Changed

- **Breaking:** operators have the names used elsewhere (SQL, Excel, MongoDB, JavaScript), and
  the operand order is in the name instead of an `LHS_`/`RHS_` prefix: `RHS_STRING_CONCAT` is
  `CONCAT`, `LHS_STRING_CONCAT` is `PREPEND`, `RHS_SUB` is `SUBTRACT`, `LHS_SUB` is
  `SUBTRACT_FROM`, `MUL` is `MULTIPLY`, `RHS_DIV` is `DIVIDE`, `LHS_DIV` is `DIVIDE_INTO`,
  `TO_EPOCHMILLIS` is `TO_EPOCH_MILLIS` and `TO_ISO8601` is `TO_ISO_8601`
  ([#62](https://github.com/samuelfreitasdev/sf-json-2-json/pull/62)).
- **Breaking:** a mapping writes a constant with `"constant": X` instead of
  `"additionalTransform": { "constantSourceValue": X }`, and an operation is
  `"operation": { "operator", "operand" | "operandPath" }` instead of
  `"additionalTransform": { "operator", "constantSourceValue" | "sourcePath" }`. In the model,
  `SourceTransform` is `Operation` and `PathMapping` has `constant` and `operation`. A mapping
  with both a source and a constant is rejected (`CONSTANT_WITH_SOURCE`); before, the constant
  was ignored. `EMPTY_ADDITIONAL_TRANSFORM` and `OPERAND_WITHOUT_OPERATOR` are gone, as nothing
  can raise them any more. The app rewrites the specs it has stored when it starts
  ([#62](https://github.com/samuelfreitasdev/sf-json-2-json/pull/62)).

### Fixed

- Arithmetic on decimals gives the exact decimal result instead of a binary approximation:
  `24 × 0.1` is `2.4`, not `2.4000000000000004`. A division that never ends is rounded to 16
  significant digits ([#61](https://github.com/samuelfreitasdev/sf-json-2-json/pull/61)).

## [1.0.0] - 2026-12-09

The first release.

### Added

**Library** (`sf-core` and `sf-json-transformer`)

- Declarative JSON-to-JSON transformation: each mapping reads a JSONPath from the source and writes
  it to a JSONPath in the target, optionally through a lookup table or an operation, or writes a
  constant.
- Paths at any depth, filters (`[?(@.x > 1)]`), deep scan (`$..x`) and source functions
  (`$.sum(...)`, `first()`); a function with nothing to work on, like a path that matches nothing,
  writes nothing. Target keys may hold spaces, dots or quotes (`$['a b']['c.d']`).
- Wildcards: a mapping keeps each element at its source index, also when some elements lack the
  field; a target with as many wildcards as the source keeps every index, one with fewer merges
  the innermost levels into one list per parent, and a deep-scan or filter source fills a
  one-wildcard target as a flat list. Objects under wildcards are copied whole.
- Lookup tables translate a value into any JSON value (text, number, boolean, object or list);
  number and boolean sources match keys by their text (`1` matches `"1"`).
- Operations: text concatenation, arithmetic (exact at any size: results that outgrow their type
  widen, up to big integers and big decimals; a division keeps the fraction unless it is exact;
  [#10](https://github.com/samuelfreitasdev/sf-json-2-json/pull/10)),
  boolean logic, and date conversion between ISO-8601 instants and epoch milliseconds
  (`TO_ISO8601` writes UTC, e.g. `2026-01-15T10:30:00Z`)
  ([#2](https://github.com/samuelfreitasdev/sf-json-2-json/pull/2)). An operand path with
  wildcards is read at the indexes of each source element, so `price` times `qty` multiplies the
  fields of the same item. A missing operand skips the mapping, a source read as a list (deep
  scan, filter or list value) is operated on element by element, and an empty list is copied like
  an empty object ([#11](https://github.com/samuelfreitasdev/sf-json-2-json/pull/11)).
- A constant whose target has wildcards (`$.items[*].lines[*].unit`) fills every element the
  other mappings put in the output, at any depth and wherever it sits in the spec.
  ([#7](https://github.com/samuelfreitasdev/sf-json-2-json/pull/7))
- An explicit `null` in the source is written to the target; `NullValuePolicy.OMIT` skips it.
- The whole spec is validated before anything runs and every problem is reported, one per line
  as `CODE: description`. `SpecValidationException.errors` lists them with an
  `ErrorCode`, and the REST API returns them as `errors`
  ([#14](https://github.com/samuelfreitasdev/sf-json-2-json/pull/14)); a mapping that fails at run
  time raises `TransformationException` with an `ErrorCode` (`code` in the REST API), naming the
  path, or the type the operator expects and the one it got. Both extend `Json2JsonException`
  ([#15](https://github.com/samuelfreitasdev/sf-json-2-json/pull/15)).
- A trace of what each mapping read and wrote (`trace`), with paths normalized as
  `$['a'][0]['b']`.
- Java usage: the model classes (`TransformationModel`, `PathMapping`, `SourceTransform`,
  `LookupTable`) have overloaded constructors without their optional fields, and operators and
  rules are plain lambdas ([#21](https://github.com/samuelfreitasdev/sf-json-2-json/pull/21)).
- Kotlin API: `JsonTransformer` (options through `JsonTransformer.builder()`) compiles a spec
  once into a thread-safe `CompiledSpec`, which transforms a `Map`, a `List` or JSON text; it
  also implements the `EntityTransformerApi` port (`transform`, `trace`, `validate`), usable from
  Java ([#16](https://github.com/samuelfreitasdev/sf-json-2-json/pull/16)). Only the entry
  points, the model, the exceptions and the extension types are public, all in package
  `br.com.sf.json2json.transformer` (the rest is under `…transformer.internal`); the public API
  is recorded in `api/*.api` and checked by the build
  ([#18](https://github.com/samuelfreitasdev/sf-json-2-json/pull/18)).
- Extending the library: `JsonTransformer.builder().operator(...)` adds operators
  (`Operator.unary`/`Operator.binary`, with a `ValueType` and `swapped`), validated and
  type-checked like the built-in ones, and `.rule(...)` adds `SpecRule`s that run after the
  built-in rules, reporting with `RULE_FAILED`
  ([#17](https://github.com/samuelfreitasdev/sf-json-2-json/pull/17)).
- Runs on Java 21 or newer: compiled for Java 21 and tested on 21 and 25.
- Packaged for Maven Central under `br.com.samuelfreitas.json2json`: sources
  and javadoc jars (KDoc rendered by Dokka), signed artifacts and a POM that lists only the
  Kotlin stdlib, Jackson 3, JsonPath and kotlin-logging. A `Publish` workflow publishes on a
  `vx.y.z` tag.

**Service** (`sf-app`)

- REST API that stores specifications in PostgreSQL (R2DBC, Flyway migrations) with an optional
  description; saving an existing name creates a new active version. Invalid specs are rejected
  on save.
- `POST /api/transform` and `/api/transform/trace` run a draft spec on an input, and
  `POST /api/specification/{name}/transform` runs the active version of a saved one. Errors are
  RFC 9457 problems (400, 404, 409).

**Web client** (`sf-webcli`)

- Specs list with search, an editor with version history, and a Debugger with input, spec and
  output side by side: a JSON editor with highlighting, folding and inline errors, runs on
  Cmd/Ctrl+Enter or while typing, and highlights what the mapping under the mouse read and wrote.
  Light and dark themes. Built by Gradle and served by `sf-app` at `http://localhost:8080`.
- Debugger examples: ready-made input and spec pairs per topic (paths, wildcards, deep nesting
  down to four levels of lists, constants, lookup tables, missing values, text, numbers,
  boolean, dates and errors), on realistic documents (orders, customers, stock, accounts, logs),
  loaded from the **Examples** menu
  ([#20](https://github.com/samuelfreitasdev/sf-json-2-json/pull/20),
  [#56](https://github.com/samuelfreitasdev/sf-json-2-json/pull/56),
  [#57](https://github.com/samuelfreitasdev/sf-json-2-json/pull/57)).
- In-app documentation in sections that open and close, each with its examples (input, spec and
  output side by side), one example per operator, and **Open in Debugger** to run any of them
  ([#55](https://github.com/samuelfreitasdev/sf-json-2-json/pull/55)).

**Project**

- User documentation in `docs/` (spec reference, operations, Kotlin API, web UI, REST API,
  running and debugging, how the engine works)
  ([#1](https://github.com/samuelfreitasdev/sf-json-2-json/pull/1)).
- Tests: whole-spec scenarios, transformations over five or more levels of nesting, the
  `sf-core` model, the API and the repository adapter against PostgreSQL (Testcontainers).
- `make up` builds the app in Docker and runs it with PostgreSQL, with nothing else installed;
  the `Makefile` also sets up, builds and runs the project from the sources.
- Apache License 2.0, contributing guide, code of conduct, security policy, issue and pull
  request templates; git flow with **CI** (`./gradlew build` on JDK 21 and 25) and **PR rules** checks.

[Unreleased]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v3.2.2...HEAD
[3.2.2]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v3.2.1...v3.2.2
[3.2.1]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v3.2.0...v3.2.1
[3.2.0]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v3.1.0...v3.2.0
[3.1.0]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v3.0.0...v3.1.0
[3.0.0]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v2.0.0...v3.0.0
[2.0.0]: https://github.com/samuelfreitasdev/sf-json-2-json/compare/v1.0.0...v2.0.0
[1.0.0]: https://github.com/samuelfreitasdev/sf-json-2-json/releases/tag/v1.0.0
