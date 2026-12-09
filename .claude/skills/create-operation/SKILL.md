---
name: create-operation
description: Adds a new transformation operator to sf-json-transformer (the `operator` of a mapping's `operation`, like ADD, PREPEND, NOT or TO_EPOCH_MILLIS). Use when asked to create, add or support a new operation or operator (math, string, boolean, date…), or to change how an existing one is wired. Covers the Operator entry in OperatorRegistry, operand order, value types, tests, docs and CHANGELOG.
---

# Create a transformation operation

An operation turns the value read at `source` (and, for binary operations, a second operand from
`operation.operand` or `operation.operandPath`) into the value
written at `target`:

```json
{ "source": "$.a", "target": "$.sum", "operation": { "operator": "ADD", "operandPath": "$.b" } }
```

Every built-in operator is one `Operator` value in `OperatorRegistry.builtInOperators()`
(`sf-json-transformer/.../transformer/internal/operator/`). The spec validation, the type check,
the operand order and the execution all come from that entry: there is no other place to change.
`reference.md` (next to this file) lists the existing operators and value types.

This skill is for operators the library ships. An operator only one application needs is not a
library change: `Operator` and `ValueType` are public (`br.com.sf.json2json.transformer`), and
the application registers it with `JsonTransformer.builder().operator(...)` (see
`docs/library.md#extending`).

Follow the project's design principles (see `CLAUDE.md`): the smallest change that works, reuse
what exists (`Arithmetic` for numbers, the Kotlin stdlib, `java.time`), and ship tests with it.

## 1. Define the contract first

- **Name** in `UPPER_SNAKE_CASE`, the name the operation has elsewhere (SQL, Excel, MongoDB's
  aggregation operators, JavaScript): `MULTIPLY`, not `MUL`. The source comes first. When the
  reverse order is needed too, the swapped twin gets a name that reads in that order, as
  `SUBTRACT_FROM` (`operand - source`) for `SUBTRACT` or `PREPEND` for `CONCAT`.
- **Arity:** unary (only `source`) or binary (`source` + operand).
- **Value type** (`ValueType`): `NUMBER`, `WHOLE_NUMBER`, `TEXT` or `BOOLEAN`. The source and, for
  a binary operator, the operand must both have it; anything else fails with
  `WRONG_VALUE_TYPE` naming the type's `label`.
- **Result type and failures** (division by zero, unparsable date…).

A value type that does not exist yet is a new `ValueType` entry with its `label` and predicate;
`ValueType` is public, so that changes the API dump (`./gradlew updateKotlinAbi`).

## 2. Write the tests (they fail first)

- `OperatorRegistryTest`: add the name to the documented list, and test operand order for
  an operator and its swapped twin.
- An end-to-end case through the public API (`JsonTransformer`): a scenario file in
  `src/test/resources/transforms/scenarios/`, or the operation test of its family under
  `src/test/kotlin/.../transformer/deep/operations/`.
- `OperandTypeErrorTest`: the message for a value of the wrong type.
- Every failure from step 1 raises `TransformationException` (`Operation X failed: …`).

```bash
./gradlew :sf-json-transformer:test --tests '*OperatorRegistryTest*'
```

## 3. Add the operator

In `OperatorRegistry.builtInOperators()`, next to the operators of the same family:

```kotlin
val modulo =
    Operator.binary("MOD", ValueType.NUMBER) { a, b ->
        require(!Arithmetic.isZero(b as Number)) { "Modulo by zero is not allowed" }
        Arithmetic.remainder(a as Number, b) // a new helper next to add/subtract/multiply/divide
    }
// ...
modulo,
modulo.swapped("MOD_OF"), // only when the reverse order is needed
```

- `Operator.unary(name, type) { value -> … }` or `Operator.binary(name, type) { source, operand -> … }`.
- `swapped(name)` gives the twin in the other order: same operation, operands swapped.
- Values reach the lambda already checked against the value type, so a cast is safe.
- Guard domain rules with `require(...)`: `Operator.apply` turns the failure into a
  `TransformationException`. Don't catch it in the lambda.
- Numbers go through `Arithmetic`, so results stay exact and widen like the other operators.

## 4. Verify

```bash
./gradlew spotlessApply
./gradlew build
```

## 5. Document

- `docs/operations.md`: a row in the table of its family, with an example.
- `CHANGELOG.md`: update the operations line under `## [Unreleased]`, with the PR link.
- PR description: the value type, the operand order and the failure cases.

## Checklist

- [ ] Contract: name, arity, value type, failures
- [ ] Tests first, failing for the right reason
- [ ] One `Operator` entry in `OperatorRegistry` (and `swapped` for its twin, if any)
- [ ] `spotlessApply` + `build` green
- [ ] `docs/operations.md` and `CHANGELOG.md` updated
