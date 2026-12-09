package br.com.sf.json2json.core.transformer.model

/**
 * An [operator] applied to the source value of a mapping, with its operand: the constant [operand]
 * or the value at [operandPath], a JSONPath in the input. Unary operators take no operand.
 *
 * [operator] is the name of an operator the transformer knows, such as `ADD` or `TO_ISO_8601`; an
 * unknown name fails the spec's validation.
 */
data class Operation
@JvmOverloads
constructor(val operator: String, val operand: Any? = null, val operandPath: String? = null)
