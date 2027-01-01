# sf-json-transformer

The JSONPath transformation engine. Root conventions in [`../CLAUDE.md`](../CLAUDE.md) apply.

## Internals

Public package `br.com.sf.json2json.transformer`: only the public API lives there —
`JsonTransformer` (and its `Builder`), `CompiledSpec`, `DefaultJsonPathConfiguration`,
`NullValuePolicy`, the extension types `Operator`, `ValueType`, `Processor` and `SpecRule`, and
the errors
(`ErrorCode`, `ValidationError`, `Json2JsonException` and its two subclasses). Everything else is
under `…transformer.internal` and is `internal`; new classes there are `internal` too (see the API
dump in `api/`).

- `JsonTransformer` – entry point: builds the internal services from its `Builder` options,
  validates a spec with `builtInRules` plus the builder's rules, and returns a `CompiledSpec`;
  also the `EntityTransformerApi` port.
- `CompiledSpec` – a valid spec: its `CompiledMapping`s (kind decided once, list fills last) and
  the input handling (text parsed, `Map`/`List` copied so the output never aliases the input).
  Rules about the spec belong in the validation, not in the per-element code that runs it.
- `internal/run/` – running a compiled spec: `SpecRunner` (all mappings into one output
  document), `CompiledMapping`, `TransformationExecutor` (applies one `Mapping`),
  `SourceValueExtractor`, `LookupService`, `SourcePathTracer`.
- `internal/path/` – path handling: `PathManipulationService` (wildcard expansion into
  `PreparedMapping`s), `PathSegment` (splits a compiled path into keys and indexes without
  JsonPath, and escapes them back), `JsonPathUtils.deeplySet` (writes a value at a definite path,
  creating missing parents/arrays), `JsonPathWildcardUtil`, `JsonPathUtil`.
- `internal/operator/` – `OperatorRegistry`, which holds the built-in operators plus the
  builder's (names must be unique), and `Arithmetic` (exact number arithmetic). The type check
  and its error live in `Operator.apply`; `PREPEND`,
  `SUBTRACT_FROM` and `DIVIDE_INTO` are their twin `swapped()`.
- `internal/processor/` – `ProcessorRegistry` (built-in processors plus the builder's, names
  unique), `ProcessorChain` (runs a spec's pre- or post-processors in order) and
  `builtInProcessors` (`UNWRAP`, `REMOVE`, `REMOVE_NULLS`). `CompiledSpec` runs the pre-processors
  on the copied input and the post-processors on the output; the trace carries the pre-processed
  input, since its input paths point into it.
- `internal/validation/` – the built-in spec rules (`*Validator`, listed in `MappingRule.kt`'s
  `builtInRules`) and the scalar check.
- Tracing (`CompiledSpec.trace`): `TransformationExecutor` records a `TracedWrite` at each write
  it makes, with the input paths from `SourcePathTracer` (`AS_PATH_LIST`, or the paths inside a
  function). A new write point must record too, or the debugger stops highlighting it;
  `SpecScenarioTest` runs every scenario with and without tracing.
- Error messages live in `src/main/resources/jsonpath_transformer_resource_bundle.properties`;
  every message key used in code must exist there, or the error surfaces as a
  `MissingResourceException` instead of the intended one.

Supported operators are the entries of `OperatorRegistry.builtIn`; the spec names them as text.
To add one, follow the `create-operation` skill (`.claude/skills/create-operation/`).

## Wildcards

- Mappings with wildcards on both sides (`$[*].a.ids[*]` → `$.a[*].codes[*]`) are expanded by
  `PathManipulationService.expand` into definite mappings: one JsonPath read, whose
  `EvaluationListener` hands over each match's path and value. Each element keeps its value and
  its target as `PathSegment`s, so no element compiles a path again: a per-element
  `JsonPath.compile` was most of a run, since the concrete paths are all different and miss
  JsonPath's cache. Operand values with wildcards are read the same way, once for all elements
  and matched to each by its source indexes. An element read as `null` is an explicit
  `null`, since a missing one does not match; with `DEFAULT_PATH_LEAF_TO_NULL` it does, so the
  element is then read again on its own to tell them apart.
  Same wildcard count keeps every index; fewer target wildcards flatten the innermost levels.
  An operand path with wildcards (`operation.operandPath`) takes the leading source
  indexes, so it reads the same element (`$[*].items[*].qty`) or one of its parents (`$[*].rate`).
- Single-wildcard sources (`$.a[*].n` → `$.r[*].n`) are expanded the same way, so an element
  without the field leaves a gap instead of shifting the next ones. Sources that cannot be aligned
  (deep scan `..`, filters) are written as a whole list by `TransformationExecutor.setArrayValues`.
- A constant with `[*]` in its target (no source) runs after every other mapping, in spec order:
  `TransformationExecutor.fillList` writes it at each element that
  `PathManipulationService.elementPaths` finds in the output.
- `deeplySet` only takes definite paths and throws `TARGET_NOT_DEFINITE` otherwise. Don't use
  `assert` for such checks: Gradle runs tests with assertions on and production runs without
  them, so the tests would not see what production does.
- `deeplySet` walks the output's maps and lists itself, never through JsonPath reads: going
  through JsonPath per level was the main cost of a run and contended on JsonPath's shared path
  cache across threads. It fills array gaps with `null` in a list of values and with empty
  containers (`{}`, or `[]` before another index) otherwise, and replaces a `null` parent with
  the container the next segment needs.

## JsonPath gotchas

- Build `Configuration` via `DefaultJsonPathConfiguration.configurationDefault()` (or with a
  Kotlin-module-aware `ObjectMapper`): a plain `Jackson3MappingProvider()` cannot deserialize the
  Kotlin data classes of the spec model.
- Functions on a path with `[*]` apply **per element**, so `$.a[*].n.sum()` has nothing to sum and
  the mapping is skipped. Aggregate with the function at the root instead: `$.sum($.a[*].n)`.
- Functions still throw with `SUPPRESS_EXCEPTIONS`: an aggregation with no number to work on
  throws `JsonPathException` ("empty array"), `first()`/`last()` of an empty list throws
  `IndexOutOfBoundsException`. `SourceValueExtractor.read` turns both into "nothing to read" and
  any other JsonPath error into a `TransformationException`; keep reads of source paths there.
- With `Option.SUPPRESS_EXCEPTIONS`, a missing path and an explicit `null` both read as `null`.
  Telling them apart needs a second read with a strict `Configuration` (no options); that is what
  `SourceValueResult.isExplicitNull` and `NullValuePolicy` rely on.
- Keys with spaces, dots or quotes only work in bracket notation (`$['a b']['c.d']`); keep
  `deeplySet` and any path building on bracket segments, never on `split('.')`.
- JsonPath prints compiled and matched paths with keys unescaped (`$['it's']`), so such a path
  does not compile again. Never feed one back to `JsonPath.compile`: split it with
  `PathSegment.parse`, and rebuild text with `PathSegment.text`, which escapes.

## Tests and fixtures

- Deep-nesting tests live in `src/test/kotlin/.../transformer/deep/`, one class per behaviour
  area, with shared helpers in `deep/support/` (`DeepBankFixture`, `DeepTransformationTest`).
- Wildcard and list handling must work at any depth: keep path logic level-agnostic (segments
  and `AS_PATH_LIST`, never one branch per level). `depth/` checks it with kotest-property
  (`AnyDepthPropertyTest`: random trees up to 10 levels, mixing `[*]` and fixed indexes, against
  the plain Kotlin oracles in `depth/support/NestedLists`) and a sweep of full trees 1 to 10
  levels deep (`DepthSweepTest`). A failing property prints its seed and the shrunk case.
- `src/test/resources/transforms/data/deep_bank.json` is **generated**: don't edit it by hand.
  Change `scripts/generate_deep_bank.py` (fixed seed, pinned edge cases documented in the script)
  and run `python3 scripts/generate_deep_bank.py` from this module.
- Assert against values derived from the fixture (via JsonPath), not hard-coded lists.
- Long-running tests are tagged `@Tag("slow")`.
- Whole-spec scenarios live in `src/test/resources/transforms/scenarios/`, one JSON file each
  (`description`, `input`, `spec`, and `expected` or `expectedError`), run by `SpecScenarioTest`.
  Add a file to add a case.
