# sf-json2json

[![CI](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![JDK](https://img.shields.io/badge/JDK-21%2B-orange)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7f52ff)

**Turn one JSON document into another with a spec, not code.** sf-json2json is a Kotlin library
that maps JSON declaratively: each mapping reads a **JSONPath** from the source and writes it to a
JSONPath in the target, optionally through a lookup or an operation. A new format is a new JSON
spec, not new code.

The story behind it, and what arrays taught along the way:
[Turning One JSON into Another with a Spec, Not Code](https://medium.com/@fresamuel/turning-one-json-into-another-with-a-spec-not-code-72b517d2eafc) (article on Medium).

It comes with a **Spec Studio** to write, version and debug specs in the browser:

![A tour of the Spec Studio: the saved specs, a spec in the Editor's form, then the Debugger highlighting what each mapping read and wrote, an expected output showing a difference after the input changes, and twenty runs timed in the Performance panel](docs/images/json2json-tour.gif)

## Why sf-json2json

- **Declarative.** Paths at any depth, nested wildcards that keep or flatten array indexes,
  constants, lookups, filters (`[?(@.x > 1)]`), deep scan (`..`) and functions (`$.sum(...)`).
- **[Operations](docs/operations.md) built in.** Text, arithmetic, boolean logic and dates, plus
  pre- and post-processors that reshape the whole document.
- **Safe before it runs.** A spec is validated as a whole, and every problem is reported at once,
  with the mapping it is in.
- **Traceable.** A trace tells what each mapping read and wrote, so a wrong output points to the
  mapping behind it.
- **Fast and thread-safe.** Compile a spec once and transform any number of inputs with it, in
  parallel from Kotlin coroutines or Java streams.
- **Extensible.** Add your own operators, processors and validation rules through the builder.
- **A studio around it.** A Spring Boot service stores versioned specs in PostgreSQL, and a web UI
  edits, runs and measures them. It all starts with `make up`.

## The Spec Studio

| | |
|---|---|
| **Editor.** Write a spec in a form, one row per mapping, or as JSON: both views edit the same spec, and every save is a new version. | ![Editing a spec in the form: adding a mapping with an operation, then the same spec as JSON](docs/images/spec-editor.gif) |
| **Debugger: tracing.** Point at a mapping to see what it read in the input and wrote in the output, or click an output value to find the mapping that wrote it. | ![Tracing a spec: hovering mappings, the mappings list, clicking output values, editing the input](docs/images/debugger-trace.gif) |
| **Debugger: checking.** Compare with an expected output, see errors on the mapping that caused them, and time the runs against a pinned baseline. | ![Checking a spec: expected output and differences, an error on its mapping, twenty runs and a baseline](docs/images/debugger-check.gif) |

The [web UI guide](docs/web-ui.md) shows every screen.

## Example

Input:

```json
{
  "order": {
    "id": "ORD-1",
    "status": "P",
    "customer": { "first": "Ana" },
    "items": [
      { "sku": "A-1", "price": 30.0, "qty": 2 },
      { "sku": "B-2", "price": 100.0, "qty": 1 }
    ]
  }
}
```

Spec:

```json
{
  "lookups": { "statuses": { "P": "PAID" } },
  "mappings": [
    { "source": "$.order.id", "target": "$.invoice.number" },
    { "source": "$.order.status", "target": "$.invoice.status", "lookup": "statuses" },
    { "target": "$.invoice.currency", "constant": "BRL" },
    {
      "source": "$.order.customer.first",
      "target": "$.invoice.greeting",
      "operation": { "operator": "PREPEND", "operand": "Dear " }
    },
    { "source": "$.order.items[*].sku", "target": "$.invoice.lines[*].sku" },
    {
      "source": "$.order.items[*].price",
      "target": "$.invoice.lines[*].total",
      "operation": { "operator": "MULTIPLY", "operandPath": "$.order.items[*].qty" }
    }
  ]
}
```

Output:

```json
{
  "invoice": {
    "number": "ORD-1",
    "status": "PAID",
    "currency": "BRL",
    "greeting": "Dear Ana",
    "lines": [
      { "sku": "A-1", "total": 60.0 },
      { "sku": "B-2", "total": 100.0 }
    ]
  }
}
```

## Quick start

### The library

Version 3.2.2 is released here on GitHub, but not on Maven Central yet. Until it is, install it
in your local Maven repository from the sources (JDK 21+); the default branch, `develop`, builds
the next snapshot:

```bash
git clone https://github.com/samuelfreitasdev/sf-json-2-json.git
cd sf-json-2-json
./gradlew :sf-json-transformer:publishToMavenLocal
```

```kotlin
repositories { mavenLocal() }
dependencies { implementation("br.com.samuelfreitas.json2json:sf-json-transformer:3.3.0-SNAPSHOT") }
```

```kotlin
val spec = JsonTransformer().compile(specJson) // parses and validates, once
val output: Map<String, Any?> = spec.transform(inputJson) // or a Map / List
```

### The app and the web UI

With only Docker installed (no JDK or Node.js), from the cloned repository:

```bash
make up
```

This builds the app image and starts it with PostgreSQL; open `http://localhost:8080` once it is
up (`make logs` follows it, `make stop` stops it). With JDK 21+, `make setup` and `make run` run
it from the sources instead.

**[Getting started](docs/getting-started.md)** walks through both ways step by step, and `make`
lists every command.

## Operations

| Kind    | Operators                                                               |
|---------|-------------------------------------------------------------------------|
| Text    | `CONCAT`, `PREPEND`                                                     |
| Numbers | `ADD`, `SUBTRACT`, `SUBTRACT_FROM`, `MULTIPLY`, `DIVIDE`, `DIVIDE_INTO` |
| Boolean | `AND`, `OR`, `XOR`, `NOT`                                               |
| Dates   | `TO_EPOCH_MILLIS`, `TO_ISO_8601`                                        |

The source value comes first (`SUBTRACT` is `source - operand`); `PREPEND`, `SUBTRACT_FROM` and
`DIVIDE_INTO` put the operand first (`operand - source`). [Operations](docs/operations.md) has an
example of each.

Before the mappings, `preProcessors` can change the whole input (`UNWRAP` an API envelope,
`REMOVE` fields), and after them `postProcessors` the whole output (`REMOVE_NULLS`): see
[Pre- and post-processing](docs/spec-reference.md#pre--and-post-processing). An application can
add its own processors, as it can add operators.

## Documentation

| Page                                          | What it covers                                            |
|-----------------------------------------------|-----------------------------------------------------------|
| [Getting started](docs/getting-started.md)    | Run the app with Docker only or from the sources, step by step |
| [Spec reference](docs/spec-reference.md)      | Mappings, paths, wildcards, constants, lookups, `null`, validation |
| [Operations](docs/operations.md)              | Every operator, its operand order, types and an example   |
| [Kotlin library](docs/library.md)             | Installation, API, options, tracing and errors            |
| [Web UI](docs/web-ui.md)                      | Specs, Editor, Debugger and the in-app documentation      |
| [REST API](docs/rest-api.md)                  | Transform and spec endpoints, errors                      |
| [Running and debugging](docs/running.md)      | Running the app, configuration, debugging, tests          |
| [How it works](docs/how-it-works.md)          | The engine's pipeline, with diagrams                      |
| [Measurements](docs/measurements.md)          | Speed and number figures, and how to reproduce them       |
| [Improvement ideas](docs/improvements.md)     | What could be faster or better                            |
| [References](docs/references.md)              | Standards, papers and tools behind the design             |

## Project layout

| Module                | Role                                                               |
|-----------------------|--------------------------------------------------------------------|
| `sf-json-transformer` | The transformation engine (the library).                           |
| `sf-core`             | Framework-free model of specs and mappings (part of the library).  |
| `sf-domain`           | The service's domain: versioned specs and their storage port.     |
| `sf-repository`       | PostgreSQL storage of versioned specs (R2DBC + Flyway).            |
| `sf-app`              | Spring Boot WebFlux service: REST API, serves the web UI.          |
| `sf-benchmarks`       | JMH benchmarks of the engine, run on demand.                       |
| `sf-webcli`           | React UI to write, version and debug specs.                        |

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow and
conventions, and the [Code of Conduct](CODE_OF_CONDUCT.md). To report a vulnerability, see
[SECURITY.md](SECURITY.md). Changes are listed in the [changelog](CHANGELOG.md).

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
