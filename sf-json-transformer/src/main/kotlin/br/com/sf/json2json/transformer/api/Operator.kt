package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode

/**
 * An operator a spec can name in a mapping's `additionalTransform.operator`: its [name], whether it
 * is [unary], the [type] of value it works on, and what it does.
 *
 * The source and, for a binary operator, the operand must both have [type]: otherwise the mapping
 * fails with `WRONG_VALUE_TYPE` before the operation runs. An operation that rejects its input with
 * `require(...)` (an `IllegalArgumentException`) fails with `OPERATION_FAILED` and that message.
 *
 * ```kotlin
 * val upper = Operator.unary("UPPER", ValueType.TEXT) { (it as String).uppercase() }
 * val transformer = JsonTransformer.builder().operator(upper).build()
 * ```
 */
class Operator
internal constructor(
    val name: String,
    val type: ValueType,
    val unary: Boolean,
    private val operation: (source: Any?, operand: Any?) -> Any?,
) {

    /** Applies the operator to [source] and [operand], which is ignored when it is [unary]. */
    internal fun apply(source: Any?, operand: Any?): Any? {
        requireType(source)
        if (!unary) requireType(operand)
        return try {
            operation(source, operand)
        } catch (ex: IllegalArgumentException) {
            throw ErrorCode.OPERATION_FAILED.failure(name, ex.message, cause = ex)
        }
    }

    /**
     * This operation with its operands swapped, under another [name]: `LHS_SUB` is `RHS_SUB`
     * swapped, `operand - source`.
     */
    fun swapped(name: String) =
        Operator(name, type, unary) { source, operand -> operation(operand, source) }

    private fun requireType(value: Any?) {
        if (!type.accepts(value)) {
            throw ErrorCode.WRONG_VALUE_TYPE.failure(name, type.label, ValueType.labelOf(value))
        }
    }

    companion object {
        /** An operator on the source value alone, such as `NOT`. */
        @JvmStatic
        fun unary(name: String, type: ValueType, operation: (source: Any?) -> Any?) =
            Operator(name, type, unary = true) { source, _ -> operation(source) }

        /**
         * An operator on the source value and an operand (a constant or a second path), such as
         * `ADD`.
         */
        @JvmStatic
        fun binary(
            name: String,
            type: ValueType,
            operation: (source: Any?, operand: Any?) -> Any?,
        ) = Operator(name, type, unary = false, operation)
    }
}
