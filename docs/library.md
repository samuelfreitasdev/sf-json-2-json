# Kotlin library

`sf-json-transformer` is the transformation engine; it brings `sf-core` (the spec model), Jackson 2
and Jayway JsonPath with it. Everything outside the entry points, the model and the exceptions is
`internal`.

## Installation

The artifacts are ready for Maven Central but will only be published once the library is stable.
Until then, install them in your local Maven repository (JDK 21+):

```bash
./gradlew :sf-json-transformer:publishToMavenLocal
```

```kotlin
repositories { mavenLocal() }
dependencies { implementation("io.github.samuelfreitasdev:sf-json-transformer:1.0.0-SNAPSHOT") }
```

## From JSON text

`JsonPathTransformationProvider` takes the spec and the input as JSON strings:

```kotlin
val configuration = DefaultJsonPathConfiguration.configurationDefault()
val provider = JsonPathTransformationProvider()

val spec = provider.spec(specJson, configuration) // parses and validates the whole spec
val output: Map<String, Any?> = provider.transform(inputJson, spec, configuration)
```

Parse a spec once and reuse it for every input.

## From objects

`JsonEntityTransformer` implements the `EntityTransformerApi` port from `sf-core`. It takes the
model as Kotlin objects and the input as a `Map` (a JSON object) or a `List` (a JSON array):

```kotlin
val transformer = JsonEntityTransformer()
val spec =
    TransformationModel(
        pathMappings = listOf(PathMapping(source = "$.order.id", target = "$.invoice.number"))
    )

transformer.validate(spec) // throws SpecValidationException when invalid
val output = transformer.transform(mapOf("order" to mapOf("id" to "ORD-1")), spec)
// {invoice={number=ORD-1}}
```

## Options

| Option                       | Where                                         | Default                                     |
|------------------------------|-----------------------------------------------|---------------------------------------------|
| `NullValuePolicy`            | `JsonPathTransformationProvider(policy)`, passed to `JsonEntityTransformer(transformationProvider = ...)` | `WRITE`: an explicit `null` is written. `OMIT` skips it. |
| JsonPath `Configuration`     | every call, or `JsonEntityTransformer(...)`   | `DefaultJsonPathConfiguration.configurationDefault()` |
| Jackson `ObjectMapper`       | `JsonEntityTransformer(mapper = ...)`         | `DefaultJsonPathConfiguration.objectMapperDefault()` |

Build a custom `Configuration` from a mapper with the Kotlin module registered (start from
`objectMapperDefault()`): a plain `JacksonMappingProvider()` cannot read the spec model's data
classes.

## Tracing

`transformWithTrace` (provider) and `trace` (transformer) return the output plus, for each mapping
by its index in `pathMappings`, the input paths it read and the output paths it wrote:

```kotlin
val traced = provider.transformWithTrace(inputJson, spec, configuration)
traced.output // the same output as transform
traced.trace  // [MappingTrace(index=5, writes=[TracedWrite(sources=[$['order']['items'][0]['price']],
              //   target=$['invoice']['lines'][0]['total'], operands=[$['order']['items'][0]['qty']]), ...])]
```

Paths are normalized (`$['order']['items'][0]`). A mapping that matched nothing has no writes. The
web UI's [Debugger](web-ui.md#debugger) uses the trace to highlight what a mapping touched.

## Errors

| Exception                               | When                                                                 |
|-----------------------------------------|----------------------------------------------------------------------|
| `SpecValidationException` | The spec is invalid (see [Validation](spec-reference.md#validation)). Thrown before anything runs; `errors` lists every problem as an `ErrorCode` and a description, and the message has one line per error. |
| `TransformationException`               | The spec is valid but cannot be applied to this input, and `code` says why: an operation on a value of the wrong type, a division by zero, a path JsonPath cannot read, a target that would replace what an earlier mapping wrote (a key below a value, an index into an object). |

Both extend `Json2JsonException` and are unchecked; their codes are the `ErrorCode` enum. Messages
come from `jsonpath_transformer_resource_bundle.properties`.

## Public API

The public API of each published module is recorded in `<module>/api/<module>.api` and checked by
the build. The javadoc jar is rendered from KDoc by Dokka:

```bash
./gradlew :sf-json-transformer:dokkaGenerate   # javadoc in sf-json-transformer/build/dokka
```
