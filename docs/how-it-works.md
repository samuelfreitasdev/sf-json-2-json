# How it works

This page describes the engine as it is today, to help reading and debugging it. The internals
are `internal` and expected to be refactored; the [spec format](spec-reference.md) and the
[public API](library.md) are what stays.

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

## A transformation, end to end

```mermaid
flowchart TD
    A["spec JSON"] --> P["SpecificationParser<br/>JSON → TransformationModel"]
    P --> V{"validation rules<br/>paths · operators · lookup tables"}
    V -- "errors" --> X1["TransformationSpecValidationException<br/>(every error at once)"]
    V -- "valid" --> S["JsonPathTransformationSpec"]
    S --> R["run: parse the input,<br/>start an empty output {}"]
    I["input JSON"] --> R
    R --> L["for each path mapping with a source<br/>or a definite target, in order"]
    L --> W{"[*] in source<br/>and target?"}
    W -- "yes" --> E["PathManipulationService.expandArrayPaths<br/>one definite mapping per matched element"]
    W -- "no" --> M["execute the mapping"]
    E --> M
    M --> L
    L -- "done" --> F["each constant with [*] in its target:<br/>fill every element now in the output"]
    F --> O["output Map"]
```

- The spec is parsed and validated once (`spec()`), then applied to any number of inputs
  (`transform()`).
- Every mapping writes into the same output document, so a later mapping can add to what an
  earlier one built.
- A constant whose target has wildcards (`$.items[*].currency`) has no source to say how many
  elements to write, so it runs last, over the elements the other mappings created.
- The input is read with `Option.SUPPRESS_EXCEPTIONS`: a missing path reads as nothing instead of
  throwing.
- `JsonEntityTransformer` serializes its `Map`/`List` input and model to JSON text and calls the
  provider, so both entry points run the same code.

## One mapping

`TransformationExecutor.executeTransformation` (in `components/services`):

```mermaid
flowchart TD
    A["path mapping"] --> B{"source?"}
    B -- "none, constant only" --> C["value = constantSourceValue"]
    B -- "path" --> D["SourceValueExtractor.read(source)"]
    D -- "nothing matched" --> SKIP["skip: target not written"]
    D -- "explicit null" --> N{"NullValuePolicy"}
    N -- "WRITE" --> NW["write null"]
    N -- "OMIT" --> SKIP
    D -- "value" --> LK["LookupService<br/>translate through lookupTable"]
    LK --> OP{"operator?"}
    OP -- "no" --> T
    OP -- "yes" --> OPD["read the operand:<br/>constantSourceValue or sourcePath"]
    OPD --> CHK["OperatorValidator<br/>check the types"]
    CHK --> F["OperationFactory → Operation.execute<br/>(LHS_ operators swap the operands)"]
    F --> T["write at target<br/>JsonPathUtils.deeplySet creates missing parents"]
    C --> T
    T --> TR["record a TracedWrite<br/>(only when tracing)"]
```

When the value is a list and the target has a wildcard (a filter or deep scan source), each
element is written at its own index (`setArrayValues`).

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
- **Operand paths** (`additionalTransform.sourcePath`) take the leading source indexes too, so
  `$.items[*].qty` is read from the same item as `$.items[*].price`.
- Sources that cannot be aligned with their matches (deep scan, filters) are not expanded: they
  are read as one list and written element by element.

## Operations

```mermaid
classDiagram
    direction LR
    class Operation {
        <<interface>>
        +execute(first, second)
    }
    class UnaryOperation {
        <<interface>>
        +execute(value)
    }
    class BinaryOperation {
        <<interface>>
    }
    Operation <|-- UnaryOperation
    Operation <|-- BinaryOperation
    UnaryOperation <|.. NotOperation
    UnaryOperation <|.. ToEpochMillisOperation
    UnaryOperation <|.. ToIso8601Operation
    BinaryOperation <|.. ConcatenateOperation
    BinaryOperation <|.. AddOperation
    BinaryOperation <|.. SubtractOperation
    BinaryOperation <|.. MultiplyOperation
    BinaryOperation <|.. DivideOperation
    BinaryOperation <|.. AndOperation
    BinaryOperation <|.. OrOperation
    BinaryOperation <|.. XorOperation
    OperationFactory ..> Operation : creates by operator
```

An operator name (`SourceTransform.AllowedOperation` in `sf-core`) maps to one class through
`OperationFactory`. The `LHS_` and `RHS_` variants share a class: the executor only swaps the
arguments. Numeric results keep the widest type of the two operands (`NumberTypeResolver`).

## Tracing

With tracing on, the executor records each write with the input paths it came from
(`SourcePathTracer` reads them with `AS_PATH_LIST`, or the paths inside a function such as
`$.sum(...)`). The result is a `MappingTrace` per mapping, which the Debugger uses to highlight
the input and output.

## Where to look

| Concern                              | Class                                                     |
|--------------------------------------|-----------------------------------------------------------|
| Entry points                         | `JsonPathTransformationProvider`, `JsonEntityTransformer` |
| Parsing and validation               | `SpecificationParser`, `components/validation/spec/*Validator` |
| Reading a source                     | `SourceValueExtractor`                                    |
| Wildcard expansion                   | `PathManipulationService`                                 |
| Applying one mapping                 | `components/services/TransformationExecutor`              |
| Lookups                              | `LookupService`                                           |
| Operations                           | `OperationFactory`, `components/transformation/operations` |
| Writing paths                        | `JsonPathUtils.deeplySet`                                 |
| Error messages                       | `jsonpath_transformer_resource_bundle.properties`         |
