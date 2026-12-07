# sf-json2json

[![CI](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/samuelfreitasdev/sf-json-2-json/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

A Kotlin library that turns one JSON document into another from a declarative specification:
each mapping reads a **JSONPath** from the source and writes it to a JSONPath in the target,
optionally through a lookup table or an operation.

- Paths at any depth, including nested wildcards that keep or flatten array indexes
- Constants, lookup tables, filters (`[?(@.x > 1)]`), deep scan (`..`) and functions (`$.sum(...)`)
- Operations: text concatenation, arithmetic, boolean logic and date conversion
- Validation of the whole spec before anything runs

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
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID" } }],
  "pathMappings": [
    { "source": "$.order.id", "target": "$.invoice.number" },
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" },
    { "target": "$.invoice.currency", "additionalTransform": { "constantSourceValue": "BRL" } },
    {
      "source": "$.order.customer.first",
      "target": "$.invoice.greeting",
      "additionalTransform": { "operator": "LHS_STRING_CONCAT", "constantSourceValue": "Dear " }
    },
    { "source": "$.order.items[*].sku", "target": "$.invoice.lines[*].sku" },
    {
      "source": "$.order.items[*].price",
      "target": "$.invoice.lines[*].total",
      "additionalTransform": { "operator": "MUL", "sourcePath": "$.order.items[*].qty" }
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

In Kotlin:

```kotlin
import br.com.sf.json2json.transformer.api.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider

val configuration = DefaultJsonPathConfiguration.configurationDefault()
val provider = JsonPathTransformationProvider()

val spec = provider.spec(specJson, configuration) // parses and validates
val output: Map<String, Any?> = provider.transform(inputJson, spec, configuration)
```

The [library reference](sf-json-transformer/README.md) covers the whole spec format. More
complete specs, with every operation and the error cases, live in
[`sf-json-transformer/src/test/resources/transforms/scenarios`](sf-json-transformer/src/test/resources/transforms/scenarios).

## Operations

| Kind    | Operators                                                           |
|---------|---------------------------------------------------------------------|
| Text    | `LHS_STRING_CONCAT`, `RHS_STRING_CONCAT`                            |
| Numbers | `ADD`, `MUL`, `LHS_SUB`, `RHS_SUB`, `LHS_DIV`, `RHS_DIV`            |
| Boolean | `AND`, `OR`, `XOR`, `NOT`                                           |
| Dates   | `TO_EPOCHMILLIS` (ISO-8601 text → epoch ms), `TO_ISO8601`           |

`RHS_` puts the operand on the right of the source value (`source - operand`), `LHS_` on the
left (`operand - source`). The operand is a constant (`constantSourceValue`) or another path
(`sourcePath`); a path with wildcards is read at the indexes of each source element.

## Installation

The library is ready for Maven Central but not published yet: it will be once it is stable. Until
then, build it with JDK 21+ and install it in your local Maven repository:

```bash
git clone https://github.com/samuelfreitasdev/sf-json-2-json.git
cd sf-json-2-json
./gradlew :sf-json-transformer:publishToMavenLocal
```

```kotlin
repositories { mavenLocal() }
dependencies { implementation("io.github.samuelfreitasdev:sf-json-transformer:1.0.0-SNAPSHOT") }
```

The spec format, the Kotlin API and the errors are described in
[`sf-json-transformer/README.md`](sf-json-transformer/README.md).

## Trying specs in the browser

The repository also has a service that stores versioned specs in PostgreSQL and a web client with
a **Debugger**: input, spec and output side by side, run by the real engine as you type, with an
option to highlight what each mapping reads and writes. With Docker running:

```bash
./gradlew :sf-app:bootRun
```

Then open `http://localhost:8080`.

## Project layout

| Module                | Role                                                               |
|-----------------------|--------------------------------------------------------------------|
| `sf-json-transformer` | The transformation engine (the library).                           |
| `sf-core`             | Framework-free model of specs and mappings (part of the library).  |
| `sf-domain`           | The service's domain: versioned specs and their storage port.     |
| `sf-repository`       | PostgreSQL storage of versioned specs (R2DBC + Flyway).            |
| `sf-app`              | Spring Boot WebFlux service to manage specs.                       |
| `sf-webcli`           | React UI to edit and try specs.                                    |

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow and
conventions, and the [Code of Conduct](CODE_OF_CONDUCT.md). To report a vulnerability, see
[SECURITY.md](SECURITY.md).

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
