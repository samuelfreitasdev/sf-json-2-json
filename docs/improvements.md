# Improvement ideas

Candidates found by reading the code at commit `f6e3443`. None is implemented or promised; each one has an issue.

## Speed

A benchmark module with JMH would give steadier figures than the timing loops of
[`Candidates.java`](measurements/Candidates.java), run with
`docs/measurements/reproduce.sh candidates`, and would catch a slowdown before it is merged
([#115](https://github.com/samuelfreitasdev/sf-json-2-json/issues/115)).

## Behaviour and features

- Read decimals in JSON text as `BigDecimal`
  ([#109](https://github.com/samuelfreitasdev/sf-json-2-json/issues/109)).
- Authentication in the service, which has none ([#116](https://github.com/samuelfreitasdev/sf-json-2-json/issues/116)).
- Publishing the library on Maven Central ([#117](https://github.com/samuelfreitasdev/sf-json-2-json/issues/117)).
- Streaming for large documents; today input and output are held in memory ([#118](https://github.com/samuelfreitasdev/sf-json-2-json/issues/118)).
- More than one operation per mapping ([#119](https://github.com/samuelfreitasdev/sf-json-2-json/issues/119)).
