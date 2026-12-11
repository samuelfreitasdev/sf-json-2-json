# sf-json2json

[![CI](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![JDK](https://img.shields.io/badge/JDK-21%2B-orange)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7f52ff)

A Kotlin library that turns one JSON document into another from a declarative specification:
each mapping reads a **JSONPath** from the source and writes it to a JSONPath in the target,
optionally through a lookup or an operation. Each new format needs only a JSON spec, not new code.

- Paths at any depth, including nested wildcards that keep or flatten array indexes
- Constants, lookups, filters (`[?(@.x > 1)]`), deep scan (`..`) and functions (`$.sum(...)`)
- [Operations](docs/operations.md): text concatenation, arithmetic, boolean logic and date conversion
- Validation of the whole spec before anything runs, with every problem reported at once
- A trace of what each mapping read and wrote, for debugging

Around the library, a Spring Boot service stores versioned specs in PostgreSQL, and a web UI lets
you write them, in a form or as JSON, and watch them run:

![The Debugger tracing a saved spec: pointing at each mapping highlights what it read in the input and wrote in the output, the mappings list counts them, clicking an output value pins the mapping that wrote it, a changed quantity updates the total; then an example whose pre-processor unwraps an API envelope](docs/images/debugger-trace.gif)

More in motion in the [web UI guide](docs/web-ui.md): editing a spec in the form, and checking
one against an expected output, its errors and its performance.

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

Version 3.2.0 is released here on GitHub, but not on Maven Central yet. Until it is, install it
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

## Project layout

| Module                | Role                                                               |
|-----------------------|--------------------------------------------------------------------|
| `sf-json-transformer` | The transformation engine (the library).                           |
| `sf-core`             | Framework-free model of specs and mappings (part of the library).  |
| `sf-domain`           | The service's domain: versioned specs and their storage port.     |
| `sf-repository`       | PostgreSQL storage of versioned specs (R2DBC + Flyway).            |
| `sf-app`              | Spring Boot WebFlux service: REST API, serves the web UI.          |
| `sf-webcli`           | React UI to write, version and debug specs.                        |

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow and
conventions, and the [Code of Conduct](CODE_OF_CONDUCT.md). To report a vulnerability, see
[SECURITY.md](SECURITY.md). Changes are listed in the [changelog](CHANGELOG.md).

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
