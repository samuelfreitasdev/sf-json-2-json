# sf-json-transformer

The transformation engine of sf-json2json: it turns one JSON document into another from a
declarative spec of **JSONPath** mappings. The project's [README](../README.md) has a complete
example; this page is the reference for the spec format and the Kotlin API.

## Installation

Not published yet: the artifacts are ready for Maven Central and will be published once the
library is stable. Until then, install it in your local Maven repository:

```bash
./gradlew :sf-json-transformer:publishToMavenLocal
```

```kotlin
repositories { mavenLocal() }
dependencies { implementation("io.github.samuelfreitasdev:sf-json-transformer:1.0.0-SNAPSHOT") }
```

It brings `sf-core` (the spec model), Jackson 2 and Jayway JsonPath with it.

## Usage

From JSON text, with `JsonPathTransformationProvider`:

```kotlin
val configuration = DefaultJsonPathConfiguration.configurationDefault()
val provider = JsonPathTransformationProvider()

val spec = provider.spec(specJson, configuration) // parses and validates the whole spec
val output: Map<String, Any?> = provider.transform(inputJson, spec, configuration)
```

From objects, with `JsonEntityTransformer` (it implements `EntityTransformerApi` from `sf-core`):

```kotlin
val transformer = JsonEntityTransformer()
val spec =
    TransformationModel(
        pathMappings = listOf(PathMapping(source = "$.order.id", target = "$.invoice.number"))
    )

transformer.validate(spec) // throws TransformationSpecValidationException when invalid
val output = transformer.transform(mapOf("order" to mapOf("id" to "ORD-1")), spec)
// {invoice={number=ORD-1}}
```

The input is a `Map` (a JSON object) or a `List` (a JSON array). `JsonEntityTransformer` takes an
`ObjectMapper`, a provider and a JsonPath `Configuration`, all optional; `JsonPathTransformationProvider`
takes a `NullValuePolicy` (below). Everything else in the library is internal.

### Tracing

`transformWithTrace` (provider) and `trace` (transformer) return the same output plus, for each
mapping by its index, the input paths it read and the output paths it wrote, as normalized paths
(`$['order']['items'][0]['price']`). A mapping that matched nothing has no writes. The web client's
Debugger uses it to highlight what a mapping touches.

## Spec format

```json
{
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID" } }],
  "pathMappings": [
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" }
  ]
}
```

| Path mapping field     | Meaning                                                                     |
|------------------------|-----------------------------------------------------------------------------|
| `source`               | JSONPath read from the input. Optional when the mapping writes a constant.  |
| `target`               | JSONPath written in the output; missing objects and arrays are created.     |
| `lookupTable`          | Name of a table in `lookupTables` that translates the source value.         |
| `additionalTransform`  | A constant, or an operation on the source value (below).                    |

Mappings run in order, and each one writes into the same output document.

### Paths

- Properties and indexes: `$.order.id`, `$.items[0]`, `$.items[-1]`.
- Keys with spaces, dots or quotes need bracket notation: `$.customer['first name']`.
- Filters (`$.items[?(@.qty > 1)].sku`), deep scan (`$..sku`) and functions
  (`$.sum($.items[*].price)`) work in sources.
- The input may be an array: `$[*].name`.

### Arrays and wildcards

With `[*]` on both sides, each element is written at the same index:

```json
{ "source": "$.orders[*].items[*].sku", "target": "$.lines[*].skus[*]" }
```

- An element without the source field leaves a gap (`null`, or `{}` in a list of objects) instead
  of shifting the next elements.
- Fewer wildcards in the target flatten the innermost levels: `$.orders[*].items[*].sku` →
  `$.allSkus[*]`.
- More wildcards in the target than in the source are rejected when the spec is validated.
- Sources that cannot be aligned element by element (deep scan, filters) are written as one list.
- A function on a path with `[*]` applies to each element: to aggregate, put the function at the
  root (`$.sum($.items[*].price)`, not `$.items[*].price.sum()`). A function with nothing to work
  on (the sum of an empty list) skips the mapping.

### Constants and lookup tables

```json
{ "target": "$.invoice.currency", "additionalTransform": { "constantSourceValue": "BRL" } }
```

Table keys are text; a number or boolean source is looked up by its text (`1` matches `"1"`).
The values can be any JSON value: text, a number, a boolean, an object or a list. A value that is
not in the table is written unchanged. A mapping that names a table that does not exist is rejected
when the spec is validated.

### Operations

`additionalTransform.operator` combines the source value with an operand: a constant
(`constantSourceValue`) or another path (`sourcePath`). An operand path with wildcards is read at
the indexes of each source element, so it can point at the same element or one of its parents:

```json
{
  "source": "$.order.items[*].price",
  "target": "$.invoice.lines[*].total",
  "additionalTransform": { "operator": "MUL", "sourcePath": "$.order.items[*].qty" }
}
```

| Kind    | Operators                                                 |
|---------|-----------------------------------------------------------|
| Text    | `LHS_STRING_CONCAT`, `RHS_STRING_CONCAT`                  |
| Numbers | `ADD`, `MUL`, `LHS_SUB`, `RHS_SUB`, `LHS_DIV`, `RHS_DIV`  |
| Boolean | `AND`, `OR`, `XOR`, `NOT` (unary)                         |
| Dates   | `TO_EPOCHMILLIS` (ISO-8601 text → epoch ms), `TO_ISO8601` (unary) |

`RHS_` puts the operand on the right of the source value (`source - operand`), `LHS_` on the left
(`operand - source`). Dividing two integers keeps the decimal part.

### Missing values and `null`

- A source path that matches nothing skips the mapping: the target is not written.
- An explicit `null` in the input is written as `null` (`NullValuePolicy.WRITE`, the default);
  with `NullValuePolicy.OMIT` it is skipped like a missing path.

## Errors

| Exception                               | When                                                                 |
|-----------------------------------------|----------------------------------------------------------------------|
| `TransformationSpecValidationException` | The spec is invalid: bad JSONPath, unknown operator, missing lookup table, a target with more wildcards than its source. Thrown before anything runs. |
| `TransformationException`               | The spec is valid but cannot be applied to this input, e.g. a division by zero or an operation on a value of the wrong type. |

Messages come from `jsonpath_transformer_resource_bundle.properties`.

## More examples

Every operation, the wildcard cases and the error cases are covered by whole-spec scenarios in
[`src/test/resources/transforms/scenarios`](src/test/resources/transforms/scenarios): each file
has a `description`, an `input`, a `spec` and the `expected` output (or `expectedError`).
