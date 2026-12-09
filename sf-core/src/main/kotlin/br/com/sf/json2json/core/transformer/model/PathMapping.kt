package br.com.sf.json2json.core.transformer.model

/**
 * Copies the value at [source] (a JSONPath in the input) to [target] (a JSONPath in the output).
 *
 * A mapping without [source] writes its [constant] instead. [lookupTable] names a table of the spec
 * that translates the value; [operation] then combines it with an operand.
 */
data class PathMapping
@JvmOverloads
constructor(
    val source: String? = null,
    val target: String,
    val lookupTable: String? = null,
    val operation: Operation? = null,
    val constant: Any? = null,
)
