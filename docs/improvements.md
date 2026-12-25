# Improvement ideas

Candidates found by reading the code at commit `f6e3443`. None is implemented or promised; each one has an issue. A
measured cost says what is spent today, not how much a change would gain.

The figures come from [`Candidates.java`](measurements/Candidates.java), on the machine described in
[measurements](measurements.md), in two runs of:

```bash
docs/measurements/reproduce.sh candidates
```

## Speed

| Idea | What happens today | Measured |
|------|--------------------|----------|
| Cache the `CompiledSpec` of a saved spec in the service ([#111](https://github.com/samuelfreitasdev/sf-json-2-json/issues/111)) | `TransformationService` calls `transform(input, spec)`, which compiles on every request | 20 mappings: 26 to 33 µs compiled once, 52 to 53 µs compiled per call |
| Compile definite paths once, in `CompiledSpec` ([#112](https://github.com/samuelfreitasdev/sf-json-2-json/issues/112)) | A mapping without wildcards compiles its source and target on every run | Compiling those 40 paths alone: about 7 µs |
| Read explicit `null`s under wildcards without a second, strict read ([#113](https://github.com/samuelfreitasdev/sf-json-2-json/issues/113)) | Each `null` element is read again to tell it from a missing one | 1000 elements: about 1.3 ms with `null`, 0.5 ms with a value |
| Compile an operand path once per wildcard mapping ([#114](https://github.com/samuelfreitasdev/sf-json-2-json/issues/114)) | It is compiled for each element | Not measured |

The times are for the engine alone: in the service, the database and HTTP take their own.
A benchmark module with JMH would give steadier figures than the timing loops used here, and
would catch a slowdown before it is merged ([#115](https://github.com/samuelfreitasdev/sf-json-2-json/issues/115)).

## Behaviour and features

- Read decimals in JSON text as `BigDecimal`
  ([#109](https://github.com/samuelfreitasdev/sf-json-2-json/issues/109)).
- Authentication in the service, which has none ([#116](https://github.com/samuelfreitasdev/sf-json-2-json/issues/116)).
- Publishing the library on Maven Central ([#117](https://github.com/samuelfreitasdev/sf-json-2-json/issues/117)).
- Streaming for large documents; today input and output are held in memory ([#118](https://github.com/samuelfreitasdev/sf-json-2-json/issues/118)).
- More than one operation per mapping ([#119](https://github.com/samuelfreitasdev/sf-json-2-json/issues/119)).
