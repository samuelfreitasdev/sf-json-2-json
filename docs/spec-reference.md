# Spec reference

A spec is a JSON document with two parts: `mappings`, the list of work to do, and `lookups`, the
translation tables some mappings use, by name. Mappings run in order, and each one writes into
the same output document; a constant that fills a list runs after the others (see
[Constants](#constants)). Two optional lists, `preProcessors` and `postProcessors`, change the
whole input before the mappings and the whole output after them (see
[Pre- and post-processing](#pre--and-post-processing)). A mapping's fields follow MapStruct's
`@Mapping`: `source`, `target`, `constant`.

```json
{
  "lookups": { "statuses": { "P": "PAID" } },
  "mappings": [
    { "source": "$.order.id", "target": "$.invoice.number" },
    { "source": "$.order.status", "target": "$.invoice.status", "lookup": "statuses" }
  ]
}
```

| Mapping field | Meaning                                                                    |
|---------------|----------------------------------------------------------------------------|
| `source`      | JSONPath read from the input. Optional when the mapping writes a constant. |
| `target`      | JSONPath written in the output; missing objects and arrays are created.    |
| `lookup`      | Name of one of the `lookups`, which translates the source value.           |
| `constant`    | A value written as is, in place of `source` (see [Constants](#constants)). |
| `operation`   | An [operation](operations.md) on the source value.                         |
| `operations`  | A list of operations applied in order, in place of `operation`.            |

| `operation` field | Meaning                                             |
|-------------------|-----------------------------------------------------|
| `operator`        | One of the [operations](operations.md).             |
| `operand`         | A constant operand.                                 |
| `operandPath`     | A JSONPath in the input whose value is the operand. |

`operand` and `operandPath` are mutually exclusive, and unary operators take neither.

With `operations`, each one works on the result of the one before:

```json
{
  "source": "$.price",
  "target": "$.total",
  "operations": [
    { "operator": "MULTIPLY", "operandPath": "$.qty" },
    { "operator": "ADD", "operand": 5 }
  ]
}
```

A mapping cannot have both `operation` and `operations`. A missing operand in any step skips the
mapping.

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
{ "target": "$.invoice.currency", "constant": "BRL" }
```

Constants are scalars: text, a number or a boolean.

A target with wildcards fills every element the other mappings put in the output, at any depth,
wherever the constant sits in the spec: these mappings run after all the others.

```json
{ "target": "$.invoice.items[*].lines[*].unit", "constant": "UN" }
```

Every line of every item gets `"unit": "UN"`; an item without `lines` gets nothing, and nothing is
written when the output has no `items`. A fixed index next to a wildcard works the same way, in
either order: `$.invoice.items[*].lines[0].unit` writes in the first line of each item that has
one, and `$.invoice.items[2].lines[*].unit` in every line of the third item, if there is one. A constant without wildcards runs in its place, so a later
mapping writing the same target replaces it.

## Lookups

```json
{
  "lookups": { "statuses": { "P": "PAID", "C": "CANCELLED" } },
  "mappings": [
    { "source": "$.order.status", "target": "$.invoice.status", "lookup": "statuses" }
  ]
}
```

- `lookups` is an object: each key is a lookup's name (a letter, then letters, digits or `_`), and
  its value is the table, from source value to translated value. A name given twice in the JSON
  makes the spec unreadable.
- Keys are text; a number or boolean source is looked up by its text (`1` matches `"1"`).
- Values can be any JSON value: text, a number, a boolean, an object or a list.
- A value that is not in the table is written unchanged.
- A list source is translated element by element.
- A mapping that names a lookup that does not exist is rejected when the spec is validated.

A lookup runs before the operation, so the operation sees the translated value.

## Missing values and `null`

- A source path that matches nothing skips the mapping: the target is not written.
- An explicit `null` in the input is written as `null` (`NullValuePolicy.WRITE`, the default).
  With `NullValuePolicy.OMIT` it is skipped like a missing path. Lookups and operations are not
  applied to `null`.

## Pre- and post-processing

```json
{
  "preProcessors":  [{ "processor": "UNWRAP", "args": { "path": "$.data" } }],
  "mappings":   [{ "source": "$.orders[*].id", "target": "$.invoices[*].number" }],
  "postProcessors": [{ "processor": "REMOVE_NULLS" }]
}
```

`preProcessors` run in order on the input, and the mappings read what the last one returned.
`postProcessors` run in order on the output the mappings wrote. Each step names a `processor` and
gives it `args`.

| Processor      | `args`                     | What it does                                                                                   |
|----------------|----------------------------|------------------------------------------------------------------------------------------------|
| `UNWRAP`       | `path`: one definite path  | The object or list at `path` becomes the whole document: `{"data": {...}}` → `{...}`.          |
| `REMOVE`       | `paths`: a list of paths   | Deletes every field or element the paths match, wildcards included; a path that matches nothing is skipped. The root (`$`) is refused. |
| `REMOVE_NULLS` | none                       | Drops the fields whose value is `null`, at any depth; list elements keep their positions.     |

- A pre-processor may return an object or a list; a post-processor must return an object, as the
  output is one. Anything else fails the transformation (`PROCESSOR_FAILED`), as does a processor
  that rejects its document (`UNWRAP` with nothing at its path).
- An unknown processor (`UNKNOWN_PROCESSOR`) or `args` the processor refuses
  (`INVALID_PROCESSOR_ARGS`) are validation errors, reported after those of the mappings and the
  lookups.
- An application adds its own processors to the library: see [Extending](library.md#extending).

## Validation

The whole spec is checked before anything runs, and every problem is reported at once, one line
each (`CODE: description`; the codes are the `ErrorCode` enum). Errors come mapping by mapping,
then the lookups. It is rejected when:

- the spec has a field the format does not know (a misspelled one, or `pathMappings` from the
  format before 3.0.0), or gives the same name twice in one object;
- a path is not valid JSONPath, or a target is neither a definite path nor a wildcard array;
- a target is the root (`$`) or starts with a list index (`$[0]`, `$[*]`): the output is always an
  object, so a target names one of its fields;
- a target, or an operand path, has more wildcards than its source;
- a mapping has neither a source nor a constant, or has both;
- an operator is unknown, a binary operator has no operand, a unary operator has one, or an
  operator has no source;
- a constant or an operand is not a scalar, or `operand` and `operandPath` are both set;
- a lookup name is invalid or too long, or a mapping names a lookup that does not exist;
- a processor is unknown, or refuses its `args`.

Errors that depend on the input (an operation on a value of the wrong type, a division by zero)
are raised while transforming. See [Errors](library.md#errors).

## More examples

Every operation, the wildcard cases and the error cases are covered by whole-spec scenarios in
[`sf-json-transformer/src/test/resources/transforms/scenarios`](../sf-json-transformer/src/test/resources/transforms/scenarios):
each file has a `description`, an `input`, a `spec` and the `expected` output (or
`expectedError`). Paste a scenario's `input` and `spec` into the [Debugger](web-ui.md#debugger)
to explore it.
