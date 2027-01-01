# Kotlin library

`sf-json-transformer` is the transformation engine; it brings `sf-core` (the spec model), Jackson 3
and Jayway JsonPath with it. Its public API (the entry points, the options, the extension types and
the errors) is in package `br.com.sf.json2json.transformer`; everything under
`…transformer.internal` is `internal`. It works from Kotlin and Java alike.

## Installation

The artifacts are ready for Maven Central; 3.2.2 is released on GitHub but not published there
yet. Until it is, install them in your local Maven repository from the sources (JDK 21+); the
default branch, `develop`, builds the next snapshot:

```bash
./gradlew :sf-json-transformer:publishToMavenLocal
```

```kotlin
repositories { mavenLocal() }
dependencies { implementation("br.com.samuelfreitas.json2json:sf-json-transformer:3.3.0-SNAPSHOT") }
```

## Usage

`JsonTransformer` is the entry point. `compile` validates a spec once and returns a
`CompiledSpec`, which transforms any number of inputs: a `Map` (a JSON object), a `List` (a JSON
array) or JSON text. The input is never changed.

```kotlin
val transformer = JsonTransformer()
val spec =
    transformer.compile(
        MappingSpec(
            mappings = listOf(Mapping(source = "$.order.id", target = "$.invoice.number"))
        )
    ) // throws SpecValidationException when invalid; compile(specJson) reads a spec as text

spec.transform(mapOf("order" to mapOf("id" to "ORD-1"))) // {invoice={number=ORD-1}}
spec.transform("""{ "order": { "id": "ORD-2" } }""")     // {invoice={number=ORD-2}}
```

`JsonTransformer` also implements the `EntityTransformerApi` port from `sf-core`
(`transform(input, model)`, `trace`, `validate`), which compiles the spec on each call. Both
classes are thread-safe.

### Many inputs in parallel

A `CompiledSpec` holds no state between calls, so one compiled spec can transform many inputs at
the same time, on as many threads as you like. The library starts no threads itself: the caller
chooses them. A transformation is CPU work with no I/O, so a pool sized to the CPU cores fits it
best. Compile once, then share the spec:

```kotlin
val spec = JsonTransformer().compile(specJson)

// Kotlin coroutines: Dispatchers.Default has one thread per core.
val outputs = coroutineScope {
    inputs.map { input -> async(Dispatchers.Default) { spec.transform(input) } }.awaitAll()
}
```

```java
// Java: a parallel stream runs on the common ForkJoinPool, also sized to the cores.
List<Map<String, Object>> outputs = inputs.parallelStream().map(spec::transform).toList();
```

- In both examples, the first input that fails (`TransformationException`) fails the whole batch.
  To keep a result for each input, catch inside the task: `runCatching { spec.transform(input) }`.
- Your own `Operator`s and `Processor`s run on the same threads, so they must be thread-safe too:
  keep them free of shared mutable state.
- In a server built on an event loop (WebFlux, Ktor), run transformations of large inputs on
  such a pool, not on the event loop: `withContext(Dispatchers.Default) { spec.transform(input) }`.

### Memory

Inputs are expected to be **up to 4 MB** of JSON. Larger ones are not refused by the library, but
they are outside what it is meant for: split them before transforming
([Streaming large documents](streaming.md)).

A transformation holds the input, the parsed document and the whole output in memory; nothing is
streamed. From JSON text to the output's bytes, a list of orders needed a heap of about 13 to 15
times the size of the input, for inputs of 10 to 200 MB ([figures](measurements.md#memory)).
Measure your own documents before relying on that ratio, and multiply by the number of
transformations you run in parallel.

### From Java

```java
CompiledSpec spec = new JsonTransformer().compile(specJson);
Map<String, Object> output = spec.transform(inputJson);

JsonTransformer custom =
        JsonTransformer.builder()
                .nullValuePolicy(NullValuePolicy.OMIT)
                .operator(Operator.unary("UPPER", ValueType.TEXT, v -> ((String) v).toUpperCase()))
                .build();
MappingSpec model =
        new MappingSpec(Map.of(), List.of(new Mapping("$.order.id", "$.invoice.number")));
```

The model classes have constructors without their optional fields (`new Mapping(source,
target)`, `new Operation("NOT")`), and Kotlin properties read as getters
(`error.getErrors()`, `error.getCode()`).

## Options

```kotlin
val transformer =
    JsonTransformer.builder()
        .nullValuePolicy(NullValuePolicy.OMIT)
        .configuration(DefaultJsonPathConfiguration.configurationDefault())
        .build()
```

| Option                   | Default                                                             |
|--------------------------|---------------------------------------------------------------------|
| `nullValuePolicy`        | `WRITE`: an explicit `null` in the input is written. `OMIT` skips it. |
| `configuration`          | `DefaultJsonPathConfiguration.configurationDefault()`               |

Build a custom JsonPath `Configuration` from a mapper with the Kotlin module registered (start
from `DefaultJsonPathConfiguration.objectMapperDefault()`): a plain `Jackson3MappingProvider()`
cannot read the spec model's data classes.

## Tracing

`trace` returns the output plus, for each mapping by its index in `mappings`, the input paths
it read and the output paths it wrote:

```kotlin
val traced = spec.trace(input)
traced.output // the same output as transform
traced.trace  // [MappingTrace(index=5, writes=[TracedWrite(sources=[$['order']['items'][0]['price']],
              //   target=$['invoice']['lines'][0]['total'], operands=[$['order']['items'][0]['qty']]), ...])]
```

Paths are normalized (`$['order']['items'][0]`). A mapping that matched nothing has no writes.
When the spec has pre-processors, `traced.input` is the input they returned: the input paths
point into it, not into the input you passed. Without them it is `null`. The output paths point
into the output before the post-processors. The
web UI's [Debugger](web-ui.md#debugger) uses the trace to highlight what a mapping touched.

## Extending

Add operators, processors and validation rules through the builder; they apply to that
transformer only.

```kotlin
val transformer =
    JsonTransformer.builder()
        .operator(Operator.unary("UPPER", ValueType.TEXT) { (it as String).uppercase() })
        .operator(Operator.binary("MAX", ValueType.NUMBER) { a, b -> maxOf((a as Number).toDouble(), (b as Number).toDouble()) })
        .processor(Processor.of("UNWRAP_ITEMS") { document, _ -> (document as Map<*, *>)["items"] })
        .rule { spec ->
            if (spec.lookups.isEmpty()) emptyList()
            else listOf(ValidationError(ErrorCode.RULE_FAILED, "Lookups are not allowed"))
        }
        .build()
```

- **Operators** (`Operator.unary` / `Operator.binary`) are named in a spec like the built-in
  ones, and validated the same way: an unknown name, a missing operand or an operand on a unary
  operator is a validation error. The source and the operand must have the `ValueType` the
  operator declares (`NUMBER`, `WHOLE_NUMBER`, `TEXT`, `BOOLEAN`), or the mapping fails with
  `WRONG_VALUE_TYPE`; reject other inputs with `require(...)`, which fails with
  `OPERATION_FAILED` and your message. `swapped("NAME")` gives the same operation with source and
  operand swapped, as `SUBTRACT_FROM` is to `SUBTRACT`. A name already taken makes `build()` throw
  `IllegalArgumentException`.
- **Processors** (`Processor.of(name) { document, args -> ... }`) are named in a spec's
  `preProcessors` and `postProcessors`, like the built-in `UNWRAP`, `REMOVE` and `REMOVE_NULLS`.
  They get the whole document (an object or a list) and the step's `args`, and return the
  document to pass on. `Processor.of(name, check) { ... }` also checks the `args` when the spec is
  compiled: `check` returns why they are refused (an `INVALID_PROCESSOR_ARGS` error), or `null`.
  Reject a document with `require(...)`, which fails with `PROCESSOR_FAILED` and your message.
  Keep them free of network calls: fetch what an enricher needs before transforming, and give it
  to the processor. A name already taken makes `build()` throw `IllegalArgumentException`.
- **Rules** (`SpecRule`) check the whole `MappingSpec` on each `compile` and return its
  problems, usually with the `RULE_FAILED` code and your own description. They run after the
  built-in rules, and all errors are reported together.

`transformer.operators` and `transformer.processors` list what its specs can name: the library's,
then the ones added. Each `Operator` tells its `name`, the `type` of value it works on and whether
it is `unary`; a spec editor can offer them.

## Errors

| Exception                               | When                                                                 |
|-----------------------------------------|----------------------------------------------------------------------|
| `SpecValidationException` | The spec is invalid (see [Validation](spec-reference.md#validation)). Thrown before anything runs; `errors` lists every problem as an `ErrorCode`, a description and, for a problem in a mapping, its index in `mappings` (`mapping`); the message has one line per error. |
| `TransformationException`               | The spec is valid but cannot be applied to this input, and `code` says why: an operation on a value of the wrong type, a division by zero, a path JsonPath cannot read, a target that would replace what an earlier mapping wrote (a key below a value, an index into an object). `mapping` is the index of the mapping that failed, null when a processor did. |

Both extend `Json2JsonException` and are unchecked; their codes are the `ErrorCode` enum. Messages
come from `jsonpath_transformer_resource_bundle.properties`.

## Public API

The public API of each published module is recorded in `<module>/api/<module>.api` and checked by
the build. The javadoc jar is rendered from KDoc by Dokka:

```bash
./gradlew :sf-json-transformer:dokkaGenerate   # javadoc in sf-json-transformer/build/dokka
```
