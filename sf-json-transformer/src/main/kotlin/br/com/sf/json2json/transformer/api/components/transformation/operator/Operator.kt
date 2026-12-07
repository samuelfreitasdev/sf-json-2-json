package br.com.sf.json2json.transformer.api.components.transformation.operator

import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import java.math.BigInteger

/**
 * An operator of a spec: its [name], whether it is [unary], the [type] of value it works on, and
 * what it does. The source and, for a binary operator, the operand must both have [type]; the check
 * and its error live here, in one place.
 */
internal class Operator(
    val name: String,
    val type: ValueType,
    val unary: Boolean,
    private val operation: (source: Any?, operand: Any?) -> Any?,
) {

    /** Applies the operator to [source] and [operand], which is ignored when it is [unary]. */
    fun apply(source: Any?, operand: Any?): Any? {
        requireType(source)
        if (!unary) requireType(operand)
        // Operations guard their inputs with require(...), e.g. division by zero.
        return try {
            operation(source, operand)
        } catch (ex: IllegalArgumentException) {
            throw TransformationException("Operation $name failed: ${ex.message}", ex)
        }
    }

    /** The same operation with its operands swapped: `LHS_SUB` is `operand - source`. */
    fun swapped(name: String) =
        Operator(name, type, unary) { source, operand -> operation(operand, source) }

    private fun requireType(value: Any?) {
        if (!type.accepts(value)) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.INVALID_OPERATOR_FOR_TYPE,
                    name,
                    type.label,
                    ValueType.labelOf(value),
                )
            )
        }
    }

    companion object {
        fun unary(name: String, type: ValueType, operation: (Any?) -> Any?) =
            Operator(name, type, unary = true) { source, _ -> operation(source) }

        fun binary(name: String, type: ValueType, operation: (Any?, Any?) -> Any?) =
            Operator(name, type, unary = false, operation)
    }
}

/** The kinds of value an [Operator] works on, named as the error messages name them. */
internal enum class ValueType(val label: String, val accepts: (Any?) -> Boolean) {
    NUMBER("numeric", { it is Number }),
    WHOLE_NUMBER(
        "whole number",
        { it is Int || it is Long || it is Short || it is Byte || it is BigInteger },
    ),
    TEXT("string", { it is String }),
    BOOLEAN("boolean", { it is Boolean });

    companion object {
        /** The label of the kind [value] has, or a plain name for what no operator takes. */
        fun labelOf(value: Any?): String =
            when (value) {
                null -> "null"
                is Map<*, *> -> "object"
                is List<*> -> "list"
                else ->
                    entries.firstOrNull { it != WHOLE_NUMBER && it.accepts(value) }?.label
                        ?: value::class.simpleName.orEmpty()
            }
    }
}
