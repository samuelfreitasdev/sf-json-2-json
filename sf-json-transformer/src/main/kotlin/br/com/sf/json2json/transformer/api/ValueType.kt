package br.com.sf.json2json.transformer.api

import java.math.BigInteger

/** The kinds of value an [Operator] works on, named by [label] as the error messages name them. */
enum class ValueType(val label: String, private val predicate: (Any?) -> Boolean) {
    /** Any number: `Int`, `Long`, `Double`, `BigInteger`, `BigDecimal`… */
    NUMBER("numeric", { it is Number }),
    /** A number without a fraction: `Int`, `Long`, `Short`, `Byte` or `BigInteger`. */
    WHOLE_NUMBER(
        "whole number",
        { it is Int || it is Long || it is Short || it is Byte || it is BigInteger },
    ),
    /** A `String`. */
    TEXT("string", { it is String }),
    /** A `Boolean`. */
    BOOLEAN("boolean", { it is Boolean });

    /** Whether [value] is of this kind. */
    fun accepts(value: Any?): Boolean = predicate(value)

    internal companion object {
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
