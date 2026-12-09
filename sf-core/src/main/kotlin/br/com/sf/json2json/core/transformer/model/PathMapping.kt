package br.com.sf.json2json.core.transformer.model

/**
 * Copies the value at [source] (a JSONPath in the input) to [target] (a JSONPath in the output).
 *
 * [source] may be left out when [additionalTransform] has a constant to write. [lookupTable] names
 * a table of the spec that translates the value; [additionalTransform] combines it with a constant
 * or another path.
 */
data class PathMapping
@JvmOverloads
constructor(
    val source: String? = null,
    val target: String,
    val lookupTable: String? = null,
    val additionalTransform: SourceTransform? = null,
)
