# Operation reference

## Existing operators

| Operator | Category | Arity | Class | Result |
|---|---|---|---|---|
| `ADD` | `numeric` | binary | `AddOperation` | `source + operand` |
| `RHS_SUB` | `numeric` | binary | `SubtractOperation` | `source - operand` |
| `LHS_SUB` | `numeric` | binary | `SubtractOperation` | `operand - source` |
| `MUL` | `numeric` | binary | `MultiplyOperation` | `source * operand` |
| `RHS_DIV` | `numeric` | binary | `DivideOperation` | `source / operand` (integer division for Int/Long) |
| `LHS_DIV` | `numeric` | binary | `DivideOperation` | `operand / source` |
| `RHS_STRING_CONCAT` | `string` | binary | `ConcatenateOperation` | `source + operand` |
| `LHS_STRING_CONCAT` | `string` | binary | `ConcatenateOperation` | `operand + source` |
| `AND` / `OR` / `XOR` | `boolean` | binary | `AndOperation` / `OrOperation` / `XorOperation` | boolean logic |
| `NOT` | `unary_boolean` | unary | `NotOperation` | `!source` |
| `TO_EPOCHMILLIS` | `unary_time` | unary | `ToEpochMillisOperation` | ISO-8601 string → epoch millis (`Long`) |
| `TO_ISO8601` | `unary_time` | unary | `ToIso8601Operation` | epoch millis (whole number) → UTC ISO-8601 instant |

`LHS_` operators reuse the `RHS_` class: the executor swaps the operands
(`TransformationExecutor.isLeftHandSideOperation`, operation-level executor).

## Where an operation is checked

| Moment | Class | What it checks |
|---|---|---|
| Spec parsing | `AdditionalTransformValidator` | operator name exists in `AllowedOperation`; unary ⇒ no operand; binary ⇒ exactly one operand (`constantSourceValue` **or** `sourcePath`); constant is scalar |
| Each mapping | `SourceValueExtractor` | ambiguous operands, `sourcePath` without operator |
| Each mapping | `OperatorValidator` | unary got no operand, binary got both, and source/operand types match the category |
| Execution | the operation's `require(...)` | domain rules (non-zero divisor, parsable date…) |

## Type acceptance per category (`OperatorValidator`)

| Source value type | Accepted categories |
|---|---|
| `Number` | `numeric`, `unary_time` |
| `String` | `string`, `unary_time` |
| `Boolean` | `boolean`, `unary_boolean` |

| Operand type | Accepted category |
|---|---|
| `Number` | `numeric` |
| `String` | `string` |
| `Boolean` | `boolean` |

A new category (e.g. `unary_string` for an `UPPERCASE` operator) must be added to these checks.
