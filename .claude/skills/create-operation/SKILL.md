---
name: create-operation
description: Adds a new transformation operator to sf-json-transformer (the `operator` of a mapping's `additionalTransform`, like ADD, LHS_STRING_CONCAT, NOT or TO_EPOCHMILLIS). Use when asked to create, add or support a new operation or operator (math, string, boolean, date…), or to change how an existing one is wired. Covers the enum in sf-core, the Operation class, factory registration, operand order, type validation, tests, CLAUDE.md and CHANGELOG.
---

# Create a transformation operation

An operation turns the value read at `source` (and, for binary operations, a second operand from
`additionalTransform.constantSourceValue` or `additionalTransform.sourcePath`) into the value
written at `target`:

```json
{ "source": "$.a", "target": "$.sum", "additionalTransform": { "operator": "ADD", "sourcePath": "$.b" } }
```

Follow the project's design principles (see `CLAUDE.md`): the smallest change that works, reuse
what exists (`NumberTypeResolver`, Kotlin stdlib, `java.time`), extend through the existing seams
instead of adding `when` branches, and ship tests with the change.

`reference.md` (next to this file) lists the existing operators, the type categories and how
each one is validated. Read it before deciding the category.

## 1. Define the contract first

Write down, before coding:

- **Name** in `UPPER_SNAKE_CASE`. Prefix `LHS_` / `RHS_` only when operand order matters:
  `RHS_X` computes `source ∘ operand`, `LHS_X` computes `operand ∘ source`.
- **Arity:** unary (only `source`) or binary (`source` + operand).
- **Category** (`SourceTransform` constants): `numeric`, `string`, `boolean`, `unary_boolean` or
  `unary_time`. Unary categories **must** start with `unary`: the validators rely on that prefix.
- **Input types, result type and failures** (e.g. division by zero, unparsable date).

If no category fits, see step 5 before going on.

## 2. Write the tests (they fail first)

Test through the public API with `JsonPathTransformationProvider`, the way the existing
operation tests do:

- In the operations test package (`src/test/kotlin/.../transformer/deep/operations/`), extend
  the class for the category (`ArithmeticOperationTest`, `StringOperationTest`,
  `BooleanOperationTest`, `DateOperationTest`) or create `<Category>OperationTest` if it is a new
  category. Use `DeepTransformationTest`, and derive expected values from the fixture.
- If that package does not exist yet, add the case to `TransformationsTest` +
  `src/test/resources/transforms/spec/operations_spec.json`.
- Cover:
  - the happy path;
  - operand order, for `LHS_`/`RHS_`;
  - a wrong input type, which must raise `TransformationException`;
  - every failure from step 1, which must also raise `TransformationException`;
  - for binary operations, both `constantSourceValue` and `sourcePath` as operand.
- Name tests after the behaviour (`subtracts the constant from every balance`). Never use case
  codes.

Run them and confirm they fail for the right reason:

```bash
./gradlew :sf-json-transformer:test --tests '*OperationTest*'
```

## 3. Add the enum entry (sf-core)

`sf-core/src/main/kotlin/br/com/sf/json2json/core/transformer/model/SourceTransform.kt`: add the
entry to `AllowedOperation` with its category, next to the operators of the same category:

```kotlin
MOD(NUMERIC),
```

That makes it accepted by `AdditionalTransformValidator` (unknown operators are rejected at spec
time) and gives `isUnary` its answer.

## 4. Implement the operation

In `sf-json-transformer/.../components/transformation/operations/`, add the class to the file of
its family (`ArithmeticOperations.kt`, `BooleanOperations.kt`, `ConcatenateOperation.kt`,
`DateTimeOperations.kt`), or to a new `<Family>Operations.kt` for a new family.

- Implement `UnaryOperation` (`execute(value)`) or `BinaryOperation` (`execute(first, second)`).
  `execute(first, second)` computes `first ∘ second`: the executor passes `(source, operand)`
  and swaps them for `LHS_` operators (step 5), so one class serves both sides.
- Guard inputs with `require(...)`, which reads like the contract. The operation-level executor
  (`components/transformation/service/TransformationExecutor`) wraps those failures in
  `TransformationException`. If a failure test gets `IllegalArgumentException` instead, that wrap
  is missing on your branch (it was added with the division-by-zero fix), so add it there rather
  than catching in the operation.
- Numbers: delegate to `NumberTypeResolver.performArithmetic(a, b) { x, y -> … }` so Int/Long/
  Float/Double combinations keep the same widening rules as the other operations.
- Keep it stateless: the factory holds one shared instance.

```kotlin
class ModuloOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for modulo"
        }
        require(secondValue.toDouble() != 0.0) { "Modulo by zero is not allowed" }
        return NumberTypeResolver.performArithmetic(firstValue, secondValue) { a, b ->
            when {
                a is Int && b is Int -> a % b
                a is Long && b is Long -> a % b
                else -> a.toDouble() % b.toDouble()
            }
        }
    }
}
```

## 5. Register it

- `components/transformation/factory/OperationFactory.kt`: add `AllowedOperation.X to XOperation()`
  to the `operations` map. If you forget, the factory throws with the `UNSUPPORTED_OPERATION`
  key, which has no message in the resource bundle yet, so it fails with `MissingResourceException`.
- **LHS operators only:** add the entry to `isLeftHandSideOperation` in
  `components/transformation/service/TransformationExecutor.kt`.
- **New category only:** `components/validation/OperatorValidator.kt` decides which source and
  operand types each category accepts (`isValidNumericOperator`, `isValidStringOperator`,
  `isValidBooleanOperator`, and the operand checks). Add the new category to the right check;
  otherwise valid inputs are rejected with `INVALID_OPERATOR_FOR_TYPE`. Add a constant in
  `SourceTransform` next to the others. Prefer reusing an existing category whenever the
  accepted types are the same.

## 6. Verify

```bash
./gradlew spotlessApply
./gradlew :sf-json-transformer:test
./gradlew build
```

All new tests pass, no existing test changed behaviour.

## 7. Document

- `CLAUDE.md`, "Transformer internals": add the operator to the list of supported operators.
- `CHANGELOG.md`: one line under `## [Unreleased]` → `### Added`, for library users, with an
  example and the PR link.
- PR description: name the category, the operand order and the failure cases.

## Checklist

- [ ] Contract written: name, arity, category, types, failures
- [ ] Tests first, through `JsonPathTransformationProvider`, failing for the right reason
- [ ] `AllowedOperation` entry with the right category
- [ ] Operation class with `require` guards (and `NumberTypeResolver` for numbers)
- [ ] Registered in `OperationFactory`
- [ ] `LHS_` → added to `isLeftHandSideOperation`
- [ ] New category → `OperatorValidator` updated and constant added
- [ ] `spotlessApply` + `build` green
- [ ] `CLAUDE.md` operator list and `CHANGELOG.md` updated
