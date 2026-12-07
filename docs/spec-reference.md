# Spec reference

A spec is a JSON document with two lists: `pathMappings`, the work to do, and `lookupTables`, the
translation tables some mappings use. Mappings run in order, and each one writes into the same
output document; a constant that fills a list runs after the others (see [Constants](#constants)).

```json
{
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID" } }],
  "pathMappings": [
    { "source": "$.order.id", "target": "$.invoice.number" },
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" }
  ]
}
```

| Path mapping field    | Meaning                                                                    |
|-----------------------|----------------------------------------------------------------------------|
| `source`              | JSONPath read from the input. Optional when the mapping writes a constant. |
| `target`              | JSONPath written in the output; missing objects and arrays are created.    |
| `lookupTable`         | Name of a table in `lookupTables` that translates the source value.        |
| `additionalTransform` | A constant, or an [operation](operations.md) on the source value.          |

| `additionalTransform` field | Meaning                                                             |
|-----------------------------|---------------------------------------------------------------------|
| `constantSourceValue`       | A constant: written as is, or used as the operand of `operator`.    |
| `sourcePath`                | A JSONPath in the input whose value is the operand of `operator`.   |
| `operator`                  | One of the [operations](operations.md).                             |

`constantSourceValue` and `sourcePath` are mutually exclusive.

## Paths

The paths are [Jayway JsonPath](https://github.com/json-path/JsonPath) expressions.

- Properties and indexes: `$.order.id`, `$.items[0]`, `$.items[-1]`.
- Keys with spaces, dots or quotes need bracket notation: `$.customer['first name']`.
- Filters (`$.items[?(@.qty > 1)].sku`), deep scan (`$..sku`) and functions
  (`$.sum($.items[*].price)`) work in sources.
- The input may be an array: `$[*].name`.

## Arrays and wildcards

With `[*]` on both sides, each element is written at the same index:

```json
{ "source": "$.orders[*].items[*].sku", "target": "$.lines[*].skus[*]" }
```

- An element without the source field leaves a gap (`null`, or `{}` in a list of objects) instead
  of shifting the next elements.
- Fewer wildcards in the target flatten the innermost levels: `$.orders[*].items[*].sku` →
  `$.allSkus[*]` gives one flat list.
- More wildcards in the target than in the source are rejected when the spec is validated.
- Sources that cannot be aligned element by element (deep scan, filters) are written as one list.
  One that matches nothing skips the mapping, while an empty list read at a definite path is
  copied as `[]`, like an empty object.
- A function on a path with `[*]` applies to each element. To aggregate, put the function at the
  root: `$.sum($.items[*].price)`, not `$.items[*].price.sum()`. A function with nothing to work
  on (the sum of an empty list) skips the mapping.

## Constants

A mapping without `source` writes its constant:

```json
{ "target": "$.invoice.currency", "additionalTransform": { "constantSourceValue": "BRL" } }
```

Constants are scalars: text, a number or a boolean.

A target with wildcards fills every element the other mappings put in the output, at any depth,
wherever the constant sits in the spec: these mappings run after all the others.

```json
{ "target": "$.invoice.items[*].lines[*].unit", "additionalTransform": { "constantSourceValue": "UN" } }
```

Every line of every item gets `"unit": "UN"`; an item without `lines` gets nothing, and nothing is
written when the output has no `items`. A fixed index next to a wildcard works the same way, in
either order: `$.invoice.items[*].lines[0].unit` writes in the first line of each item that has
one, and `$.invoice.items[2].lines[*].unit` in every line of the third item, if there is one. A constant without wildcards runs in its place, so a later
mapping writing the same target replaces it.

## Lookup tables

```json
{
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID", "C": "CANCELLED" } }],
  "pathMappings": [
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" }
  ]
}
```

- Keys are text; a number or boolean source is looked up by its text (`1` matches `"1"`).
- Values can be any JSON value: text, a number, a boolean, an object or a list.
- A value that is not in the table is written unchanged.
- A list source is translated element by element.
- A mapping that names a table that does not exist is rejected when the spec is validated.

A lookup runs before the operation, so the operation sees the translated value.

## Missing values and `null`

- A source path that matches nothing skips the mapping: the target is not written.
- An explicit `null` in the input is written as `null` (`NullValuePolicy.WRITE`, the default).
  With `NullValuePolicy.OMIT` it is skipped like a missing path. Lookups and operations are not
  applied to `null`.

## Validation

The whole spec is checked before anything runs, and every problem is reported at once, one line
each (`CODE: description`; the codes are the `ErrorCode` enum). Errors come mapping by mapping,
then the lookup tables. It is rejected when:

- a path is not valid JSONPath, or a target is neither a definite path nor a wildcard array;
- a target has more wildcards than its source;
- a mapping has neither a source nor a constant;
- an operator is unknown, a binary operator has no operand, a unary operator has one, an
  operator has no source, or an operand path has no operator;
- a constant is not a scalar, or `constantSourceValue` and `sourcePath` are both set;
- a lookup table has no name, an invalid or too long name, a duplicate name, or a mapping names a
  table that does not exist.

Errors that depend on the input (an operation on a value of the wrong type, a division by zero)
are raised while transforming. See [Errors](library.md#errors).

## More examples

Every operation, the wildcard cases and the error cases are covered by whole-spec scenarios in
[`sf-json-transformer/src/test/resources/transforms/scenarios`](../sf-json-transformer/src/test/resources/transforms/scenarios):
each file has a `description`, an `input`, a `spec` and the `expected` output (or
`expectedError`). Paste a scenario's `input` and `spec` into the [Debugger](web-ui.md#debugger)
to explore it.
