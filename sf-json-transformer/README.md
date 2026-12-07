# sf-json-transformer

The transformation engine of sf-json2json: it turns one JSON document into another from a
declarative spec of **JSONPath** mappings. It brings `sf-core` (the spec model), Jackson 2 and
Jayway JsonPath with it.

```kotlin
val configuration = DefaultJsonPathConfiguration.configurationDefault()
val provider = JsonPathTransformationProvider()

val spec = provider.spec(specJson, configuration) // parses and validates the whole spec
val output: Map<String, Any?> = provider.transform(inputJson, spec, configuration)
```

- [Kotlin library](../docs/library.md): installation, API, options, tracing and errors
- [Spec reference](../docs/spec-reference.md): the spec format
- [Operations](../docs/operations.md): every operator, with examples
- [How it works](../docs/how-it-works.md): the engine's internals, with diagrams

Whole-spec examples, including the error cases, live in
[`src/test/resources/transforms/scenarios`](src/test/resources/transforms/scenarios).
