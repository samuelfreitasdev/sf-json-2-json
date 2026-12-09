package br.com.sf.json2json.core.transformer.model

/**
 * A constant or a second path, and the [operator] that combines it with the source value.
 *
 * With no [operator] and no source in the mapping, [constantSourceValue] is written as it is. With
 * an [operator], the operand is [constantSourceValue] or the value at [sourcePath]; unary operators
 * take no operand. [operator] is the name of an operator the transformer knows, such as `ADD` or
 * `TO_ISO8601`; an unknown name fails the spec's validation.
 */
data class SourceTransform
@JvmOverloads
constructor(
    val operator: String? = null,
    val sourcePath: String? = null,
    val constantSourceValue: Any? = null,
)
