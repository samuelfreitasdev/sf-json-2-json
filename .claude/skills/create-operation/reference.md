# Operation reference

## Existing operators (`OperatorRegistry.builtInOperators()`)

| Operator | Value type | Arity | Result |
|---|---|---|---|
| `ADD` | `NUMBER` | binary | `source + operand` |
| `RHS_SUB` / `LHS_SUB` | `NUMBER` | binary | `source - operand` / `operand - source` |
| `MUL` | `NUMBER` | binary | `source * operand` |
| `RHS_DIV` / `LHS_DIV` | `NUMBER` | binary | `source / operand` / `operand / source`; whole only when exact |
| `RHS_STRING_CONCAT` / `LHS_STRING_CONCAT` | `TEXT` | binary | `source + operand` / `operand + source` |
| `AND` / `OR` / `XOR` | `BOOLEAN` | binary | boolean logic |
| `NOT` | `BOOLEAN` | unary | `!source` |
| `TO_EPOCHMILLIS` | `TEXT` | unary | ISO-8601 instant → epoch millis (`Long`) |
| `TO_ISO8601` | `WHOLE_NUMBER` | unary | epoch millis → UTC ISO-8601 instant |

## Value types (`ValueType`)

| Type | Accepts | Label in errors |
|---|---|---|
| `NUMBER` | any `Number` | `numeric` |
| `WHOLE_NUMBER` | `Int`, `Long`, `Short`, `Byte`, `BigInteger` | `whole number` |
| `TEXT` | `String` | `string` |
| `BOOLEAN` | `Boolean` | `boolean` |

## Where an operation is checked

| Moment | Where | What |
|---|---|---|
| Spec validation | `AdditionalTransformValidator` | the name is in the registry; unary ⇒ no operand; binary ⇒ one operand; operand path ⇒ operator |
| Each value | `Operator.apply` | source and operand have the value type (`INVALID_OPERATOR_FOR_TYPE`) |
| Each value | the operator's `require(...)` | domain rules (non-zero divisor, parsable date…), as `Operation X failed: …` |
