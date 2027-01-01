# Streaming large documents

A study for [#118](https://github.com/samuelfreitasdev/sf-json-2-json/issues/118): which specs
could transform a large list element by element. The engine does not stream: input and output are
held in memory ([Memory](library.md#memory)).

## Which mappings can stream

"The list" below is the one large list of the input, such as `$.orders`.

| Mapping                                                           | Element by element? |
|-------------------------------------------------------------------|---------------------|
| `$.orders[*].id` → `$.invoices[*].number`                         | Yes                 |
| Operand in the same element (`$.orders[*].qty`)                   | Yes                 |
| `lookup`, constant operand, constant filled into the output list  | Yes: all in the spec |
| Flattening a list inside an element (`$.orders[*].items[*]`)      | Yes, keeping one counter for the output list |
| Source or operand outside the list (`$.currency`)                 | Only if it comes before the list in the text, or with a second pass |
| Two output lists from the same input list                         | No: one has to be held until the other is written |
| Aggregation (`$.sum(...)`), deep scan (`$..sku`), filter on `$`   | No: they read the whole document |
| Index counted from the end (`[-1]`) or slice (`[-2:]`) of the list | No: the length is unknown until the end |
| Pre- or post-processor                                            | Not in general: it may change the whole document |

So streaming needs an analysis of the spec that refuses the "No" rows, and an API that reads from
a stream and writes to one. Both are new public surface, and neither is implemented.

## What works today

When the input is a list of independent objects, Jackson can read one element at a time and a
compiled spec can transform each. The spec's paths are then relative to the element (`$.id`, not
`$[*].id`).

```kotlin
val mapper =
    JsonMapper.builder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build()

mapper.createParser(input).use { parser ->
    mapper.createGenerator(output).use { generator ->
        require(parser.nextToken() == JsonToken.START_ARRAY) { "Input must be a list" }
        generator.writeStartArray()
        while (parser.nextToken() == JsonToken.START_OBJECT) {
            generator.writePOJO(spec.transform(parser.readValueAs(Map::class.java)))
        }
        generator.writeEndArray()
    }
}
```

Memory then depends on the largest element, not on the size of the list.
