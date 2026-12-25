# Operation reference

## Existing operators (`OperatorRegistry.builtInOperators()`)

| Operator | Value type | Arity | Result |
|---|---|---|---|
| `ADD` | `NUMBER` | binary | `source + operand` |
| `SUBTRACT` / `SUBTRACT_FROM` | `NUMBER` | binary | `source - operand` / `operand - source` |
| `MULTIPLY` | `NUMBER` | binary | `source * operand` |
| `DIVIDE` / `DIVIDE_INTO` | `NUMBER` | binary | `source / operand` / `operand / source`; whole only when exact |
| `CONCAT` / `PREPEND` | `TEXT` | binary | `source + operand` / `operand + source` |
| `AND` / `OR` / `XOR` | `BOOLEAN` | binary | boolean logic |
| `NOT` | `BOOLEAN` | unary | `!source` |
| `TO_EPOCH_MILLIS` | `TEXT` | unary | ISO-8601 instant → epoch millis (`Long`) |
| `TO_ISO_8601` | `WHOLE_NUMBER` | unary | epoch millis → UTC ISO-8601 instant |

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
| Spec validation | `OperationValidator` | the name is in the registry; unary ⇒ no operand; binary ⇒ one operand; an operator needs a source |
| Each value | `Operator.apply` | source and operand have the value type (`WRONG_VALUE_TYPE`) |
| Each value | the operator's `require(...)` | domain rules (non-zero divisor, parsable date…), as `Operation X failed: …` |
