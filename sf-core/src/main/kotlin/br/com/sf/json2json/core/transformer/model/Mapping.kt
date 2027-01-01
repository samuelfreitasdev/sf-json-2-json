package br.com.sf.json2json.core.transformer.model

/**
 * Copies the value at [source] (a JSONPath in the input) to [target] (a JSONPath in the output).
 *
 * A mapping without [source] writes its [constant] instead. [lookup] names one of the spec's
 * lookups that translates the value; [operation] then combines it with an operand, or [operations]
 * apply several in order. A mapping has one of the two.
 */
data class Mapping
@JvmOverloads
constructor(
    val source: String? = null,
    val target: String,
    val lookup: String? = null,
    val operation: Operation? = null,
    val constant: Any? = null,
    val operations: List<Operation>? = null,
)
