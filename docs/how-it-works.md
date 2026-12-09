# How it works

This page describes how the engine is built, to help reading, debugging and extending it. The
[spec format](spec-reference.md) and the [public API](library.md) are the contract; everything
under `br.com.sf.json2json.transformer.internal` is a detail that may change.

## Modules

```mermaid
flowchart LR
    webcli["sf-webcli<br/>React UI"] -- HTTP --> app["sf-app<br/>Spring Boot WebFlux"]
    app --> repo["sf-repository<br/>R2DBC + Flyway"]
    app --> transformer["sf-json-transformer<br/>engine"]
    repo --> domain["sf-domain<br/>versioned specs"]
    domain --> core["sf-core<br/>model + EntityTransformerApi"]
    transformer --> core
    repo --> db[("PostgreSQL")]

    classDef lib fill:#e0e7ff,stroke:#4f46e5,color:#1e1b4b
    class core,transformer lib
```

The highlighted modules are the published library. The app depends on the `EntityTransformerApi`
port; `TransformerConfig` plugs the engine into it.

## The library: public API and internals

```mermaid
flowchart LR
    subgraph public["br.com.sf.json2json.transformer (public)"]
        B["JsonTransformer.builder()<br/>configuration · nullValuePolicy<br/>operator(...) · rule(...)"]
        JT["JsonTransformer<br/>compile · transform · trace · validate"]
        CS["CompiledSpec<br/>transform · trace"]
        EXT["Operator · ValueType · SpecRule"]
        ERR["ErrorCode · ValidationError<br/>Json2JsonException"]
    end
    subgraph internal["…transformer.internal"]
        VAL["validation<br/>built-in rules"]
        OPS["operator<br/>OperatorRegistry · Arithmetic"]
        RUN["run<br/>SpecRunner · CompiledMapping<br/>TransformationExecutor · readers"]
        PATH["path<br/>wildcard expansion · deeplySet"]
    end
    B --> JT
    EXT -. "added through the builder" .-> B
    JT -- "validates with" --> VAL
    JT -- "returns" --> CS
    CS -- "runs with" --> RUN
    VAL --> OPS
    RUN --> OPS
    RUN --> PATH
```

- `JsonTransformer` is built once (`JsonTransformer()` or the builder). It holds the operator
  registry (built-in operators plus the added ones) and the rules (built-in rules, then the added
  ones), and shares them between the validation and the runs.
- Only the types in `br.com.sf.json2json.transformer` are public; the public API is recorded in
  `sf-json-transformer/api/sf-json-transformer.api` and checked by the build.
- `JsonTransformer` also implements the `EntityTransformerApi` port of `sf-core`, which is how
  `sf-app` uses it.

## A transformation, end to end

```mermaid
flowchart TD
    A["spec: TransformationModel<br/>(or JSON text, parsed into one)"] --> V{"compile: every rule<br/>paths · operators · lookup tables · added rules"}
    V -- "errors" --> X1["SpecValidationException<br/>(every error at once)"]
    V -- "valid" --> S["CompiledSpec<br/>each mapping's kind decided once,<br/>list fills moved last"]
    I["input: Map, List or JSON text<br/>(copied or parsed)"] --> P["preProcessors, in order"]
    P --> R
    S --> R["SpecRunner: start an empty output {}"]
    R --> K{"next mapping's kind?"}
    K -- "SINGLE" --> M["execute the mapping"]
    K -- "WILDCARD_EXPANSION" --> E["PathManipulationService.expandArrayPaths<br/>one definite mapping per matched element"]
    E --> M
    K -- "LIST_FILL" --> F["write the constant into every element<br/>the earlier mappings put in the output"]
    M -- "next mapping" --> K
    F -- "next mapping" --> K
    K -- "none left" --> Q["postProcessors, in order"]
    Q --> O["output Map"]
```

- The pre-processors change the copied input before any mapping reads it, and the
  post-processors change the output after the last mapping. Each is a `Processor` found by name
  in `ProcessorRegistry` (the built-in ones plus those added with
  `JsonTransformer.builder().processor(...)`), chained by `ProcessorChain`.
- `JsonTransformer.compile()` validates the spec once; the `CompiledSpec` it returns is applied
  to any number of inputs (`transform()` / `trace()`), from any thread.
- Each mapping gets its kind when the spec is compiled (`CompiledMapping`):
  - `SINGLE`: read once and written once (a definite path, a deep scan, a filter or a constant);
  - `WILDCARD_EXPANSION`: `[*]` on both sides, expanded per element of each input;
  - `LIST_FILL`: a constant whose target has wildcards (`$.items[*].currency`). It has no source
    to say how many elements to write, so it runs after the others, over the elements they
    created.
- Every mapping writes into the same output document, so a later mapping can add to what an
  earlier one built.
- The input is read with `Option.SUPPRESS_EXCEPTIONS`: a missing path reads as nothing instead of
  throwing.
- A `Map`/`List` input is copied in memory, not serialized, so the output never shares objects
  with the caller's input; JSON text is parsed. Anything else is an `IllegalArgumentException`.

## One mapping

`TransformationExecutor.executeTransformation` (in `internal/run`):

```mermaid
flowchart TD
    A["path mapping"] --> B{"source?"}
    B -- "none, constant only" --> C["value = constant"]
    B -- "path" --> D["SourceValueExtractor.read(source)"]
    D -- "nothing matched" --> SKIP["skip: target not written"]
    D -- "explicit null" --> N{"NullValuePolicy"}
    N -- "WRITE" --> NW["write null"]
    N -- "OMIT" --> SKIP
    D -- "value" --> LK["LookupService<br/>translate through lookupTable"]
    LK --> OP{"operator?"}
    OP -- "no" --> T
    OP -- "yes" --> OPD["read the operand:<br/>operand or operandPath"]
    OPD --> F["OperatorRegistry → Operator.apply<br/>check the types, then operate<br/>(per element for a list)"]
    OPD -- "operand path missing" --> SKIP
    F --> T["write at target<br/>JsonPathUtils.deeplySet creates missing parents"]
    C --> T
    T --> TR["record a TracedWrite<br/>(only when tracing)"]
```

When the value is a list and the target has a wildcard (a filter or deep scan source), each
element is written at its own index (`setArrayValues`). A source or operand path that matches
nothing skips the mapping; a value of the wrong type for the operator, or an operation that
rejects its input, fails with a `TransformationException` and its `ErrorCode`.

## Wildcard expansion

A mapping with `[*]` on both sides is turned into one definite mapping per element, before it
runs. JsonPath's `Option.AS_PATH_LIST` gives the concrete path of each match, and its indexes are
copied, left to right, into the target's wildcards:

```mermaid
flowchart LR
    subgraph spec["mapping"]
        M["$.orders[*].items[*].sku<br/>→ $.lines[*].skus[*]"]
    end
    subgraph matches["AS_PATH_LIST on the input"]
        P1["$['orders'][0]['items'][0]['sku']"]
        P2["$['orders'][0]['items'][1]['sku']"]
        P3["$['orders'][1]['items'][0]['sku']"]
    end
    subgraph expanded["definite mappings"]
        E1["… → $.lines[0].skus[0]"]
        E2["… → $.lines[0].skus[1]"]
        E3["… → $.lines[1].skus[0]"]
    end
    M --> P1 & P2 & P3
    P1 --> E1
    P2 --> E2
    P3 --> E3
```

- **Same number of wildcards**: every index is kept, so an element without the field leaves a gap
  instead of shifting the next ones.
- **Fewer wildcards in the target**: the leading indexes are kept and the last target wildcard
  becomes a counter, which flattens the inner lists (`$.orders[*].items[*].sku` → `$.allSkus[*]`).
- **Operand paths** (`operation.operandPath`) take the leading source indexes too, so
  `$.items[*].qty` is read from the same item as `$.items[*].price`.
- Sources that cannot be aligned with their matches (deep scan, filters) are not expanded: they
  are read as one list and written element by element.

## Operations

```mermaid
classDiagram
    direction LR
    class Operator {
        +name
        +type: ValueType
        +unary
        +apply(source, operand)
        +swapped(name) Operator
    }
    class ValueType {
        <<enumeration>>
        NUMBER
        WHOLE_NUMBER
        TEXT
        BOOLEAN
    }
    class OperatorRegistry {
        <<internal>>
        +get(name) Operator
    }
    class JsonTransformerBuilder {
        +operator(Operator)
        +rule(SpecRule)
    }
    OperatorRegistry o-- Operator : built-in and added operators
    JsonTransformerBuilder ..> OperatorRegistry : adds to
    Operator --> ValueType : source and operand must have
    Operator ..> Arithmetic : numbers
```

Each operator is one `Operator` in `OperatorRegistry` (the built-in ones plus those added with
`JsonTransformer.builder().operator(...)`): its name, whether it takes an operand, the
`ValueType` it works on, and the operation. The spec validation looks operator names up in the
registry, and `Operator.apply` checks the types before operating, so there is one place to read
or change. `PREPEND`, `SUBTRACT_FROM` and `DIVIDE_INTO` are `CONCAT`, `SUBTRACT` and `DIVIDE` with the
operands swapped (`swapped()`).
Numbers go through `Arithmetic`, which keeps results exact and widens them when needed
(`Int` → `Long` → `BigInteger`, `Double` → `BigDecimal`).

## Validation

```mermaid
flowchart LR
    SPEC["TransformationModel"] --> R1["MappingRule.of(<br/>PathMappingValidator,<br/>OperationValidator)<br/>each mapping in turn"]
    SPEC --> R2["LookupTableValidator"]
    SPEC --> R3["rules added with<br/>builder().rule(...)"]
    R1 & R2 & R3 --> ERRS["List of ValidationError<br/>(ErrorCode + description)"]
    ERRS -- "not empty" --> X["SpecValidationException"]
```

Every rule is a `SpecRule` over the whole spec; the built-in ones are listed in `builtInRules`
(`internal/validation/MappingRule.kt`) and run before the added ones. All errors are collected
and reported together, in that order, so one round trip shows everything wrong with a spec.

## Tracing

With tracing on, the executor records each write with the input paths it came from
(`SourcePathTracer` reads them with `AS_PATH_LIST`, or the paths inside a function such as
`$.sum(...)`). The result is a `MappingTrace` per mapping, which the Debugger uses to highlight
the input and output. With pre-processors, the trace also carries the input they returned, as
the input paths point into it.

## Where to look

| Concern                              | Class                                                     |
|--------------------------------------|-----------------------------------------------------------|
| Entry points and options             | `JsonTransformer` (and its `Builder`), `CompiledSpec`     |
| Parsing and validation               | `JsonTransformer.compile`, `internal/validation`          |
| Running a compiled spec              | `internal/run/SpecRunner`, `CompiledMapping`              |
| Reading a source                     | `internal/run/SourceValueExtractor`                       |
| Applying one mapping                 | `internal/run/TransformationExecutor`                     |
| Lookups                              | `internal/run/LookupService`                              |
| Wildcard expansion                   | `internal/path/PathManipulationService`                   |
| Writing paths                        | `internal/path/JsonPathUtils.deeplySet`                   |
| Operations                           | `Operator`, `ValueType`, `internal/operator`              |
| Pre- and post-processors             | `Processor`, `internal/processor`                         |
| Errors and messages                  | `ErrorCode`, `jsonpath_transformer_resource_bundle.properties` |
