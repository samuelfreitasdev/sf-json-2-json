package br.com.sf.json2json.core.transformer.model

/**
 * A transformation's [output] and where each mapping read and wrote its values. When the spec has
 * pre-processors, [input] is the document they returned: the one the mappings read, and the one the
 * trace's input paths point into. Without pre-processors it is `null`, as the paths point into the
 * input itself.
 */
data class TracedTransformation
@JvmOverloads
constructor(
    val output: Map<String, Any?>,
    val trace: List<MappingTrace>,
    val input: Any? = null,
)

/**
 * The values written by the mapping at [index] in `pathMappings`; empty when its source matched
 * nothing.
 */
data class MappingTrace(val index: Int, val writes: List<TracedWrite>)

/**
 * One value written at [target] in the output, read from [sources] in the input (empty for a
 * constant, several for a function such as `$.sum(...)`). [operands] are the paths of the other
 * operand of an operation, when it reads one. Paths are normalized: `$['a'][0]['b']`.
 */
data class TracedWrite(
    val sources: List<String>,
    val target: String,
    val operands: List<String> = emptyList(),
)
