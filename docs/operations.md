# Operations

An operation combines the value read at `source` with an operand, then writes the result to
`target`. The operand is a constant (`operand`) or the value at another path (`operandPath`). Unary operations take no operand. When the operand path is missing, the mapping
is skipped, as it is when the source is missing; under wildcards that element is left as a gap.

```json
{
  "source": "$.order.items[*].price",
  "target": "$.invoice.lines[*].total",
  "operation": { "operator": "MULTIPLY", "operandPath": "$.order.items[*].qty" }
}
```

An operand path with wildcards is read at the indexes of each source element, so it can point at
the same element (`$.order.items[*].qty`) or at one of its parents (`$.orders[*].rate` for
`$.orders[*].items[*].price`).

## Reference

The examples below run on this input:

```json
{
  "name": "Ana", "price": 30, "qty": 4, "discount": 2.5,
  "paid": true, "shipped": false,
  "createdAt": "2026-01-15T10:30:00Z", "epoch": 1768473000000
}
```

### Text

| Operator  | Result           | Example                             | Output       |
|-----------|------------------|-------------------------------------|--------------|
| `CONCAT`  | source + operand | `$.name` with `operand: "!"`        | `"Ana!"`     |
| `PREPEND` | operand + source | `$.name` with `operand: "Dear "`    | `"Dear Ana"` |

### Numbers

| Operator        | Result           | Example                                | Output |
|-----------------|------------------|----------------------------------------|--------|
| `ADD`           | source + operand | `$.price` with `operand: 5`            | `35`   |
| `SUBTRACT`      | source − operand | `$.price` with `operandPath: "$.discount"` | `27.5` |
| `SUBTRACT_FROM` | operand − source | `$.price` with `operand: 100`          | `70`   |
| `MULTIPLY`      | source × operand | `$.price` with `operandPath: "$.qty"`  | `120`  |
| `DIVIDE`        | source ÷ operand | `$.price` with `operandPath: "$.qty"`  | `7.5`  |
| `DIVIDE_INTO`   | operand ÷ source | `$.qty` with `operand: 100`            | `25`   |

The source comes first. The operations named for the other order put the operand first:
`PREPEND` ("prepend `Dear `"), `SUBTRACT_FROM` ("subtract the price from 100") and `DIVIDE_INTO`
("divide the quantity into 100").

- Whole numbers stay whole when the result is exact; otherwise the result is a decimal
  (`30 / 4` is `7.5`, not `7`).
- Mixing an integer and a decimal gives a decimal.
- Decimals are computed as the numbers written in the JSON, without binary rounding noise:
  `24 × 0.1` is `2.4` and `0.1 + 0.2` is `0.3`. A division that never ends is rounded to 16
  significant digits (`10 / 3` is `3.333333333333333`).
- Results are exact at any size: a whole number that no longer fits its type moves to a wider one
  (`2000000000 + 2000000000` is `4000000000`, and past 64 bits a big integer), and a decimal
  beyond `Double` becomes a big decimal. Numbers of any size are read and copied as they are.
- Dividing by zero fails the transformation.

### Boolean

| Operator | Result                  | Example                                       | Output  |
|----------|-------------------------|-----------------------------------------------|---------|
| `AND`    | source and operand      | `$.paid` with `operandPath: "$.shipped"`       | `false` |
| `OR`     | source or operand       | `$.paid` with `operandPath: "$.shipped"`       | `true`  |
| `XOR`    | exactly one is true     | `$.paid` with `operand: true`     | `false` |
| `NOT`    | negation (unary)        | `$.paid`                                      | `false` |

### Dates

| Operator         | Input                                      | Example       | Output                   |
|------------------|--------------------------------------------|---------------|--------------------------|
| `TO_EPOCH_MILLIS` | ISO-8601 instant text (unary)              | `$.createdAt` | `1768473000000`          |
| `TO_ISO_8601`     | whole number of epoch milliseconds (unary) | `$.epoch`     | `"2026-01-15T10:30:00Z"` |

`TO_ISO_8601` writes a UTC instant, so it is the inverse of `TO_EPOCH_MILLIS` and gives the same
output on any machine.

## Types

Each operator works on one type, and the source and the operand must both have it: `ADD` on a
text value, or `PREPEND` on a number, fails with
`Invalid operator 'ADD', expected 'numeric' but found 'string'.`. A number that should be
concatenated needs a lookup table or a source that is already text.

A source read as a list (a deep scan, a filter or a path whose value is a list) is operated on
element by element, as a lookup translates it: `$..price` with `ADD` adds to every price found.

## Adding an operation

Each operator is one `Operator` entry in `OperatorRegistry`, with its name, its arity, the value
type it works on and the operation; validation and type checks come from that entry. The
[`create-operation`](../.claude/skills/create-operation/SKILL.md) guide lists every step.

To add an operator in your own application instead, without changing the library, register it
with `JsonTransformer.builder().operator(...)`: see [Extending](library.md#extending).
