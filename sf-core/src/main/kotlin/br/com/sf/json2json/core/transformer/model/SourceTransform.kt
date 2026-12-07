package br.com.sf.json2json.core.transformer.model

/**
 * A constant or a second path, and the [operator] that combines it with the source value.
 *
 * With no [operator] and no source in the mapping, [constantSourceValue] is written as it is. With
 * an [operator], the operand is [constantSourceValue] or the value at [sourcePath]; unary operators
 * take no operand. [operator] is the name of an [AllowedOperation]; an unknown name fails the
 * spec's validation.
 */
data class SourceTransform(
    val operator: String? = null,
    val sourcePath: String? = null,
    val constantSourceValue: Any? = null,
) {
    /** The supported operators, with the [type] of value each one works on. */
    enum class AllowedOperation(val type: String) {
        LHS_STRING_CONCAT(STRING),
        RHS_STRING_CONCAT(STRING),
        ADD(NUMERIC),
        LHS_SUB(NUMERIC),
        RHS_SUB(NUMERIC),
        MUL(NUMERIC),
        LHS_DIV(NUMERIC),
        RHS_DIV(NUMERIC),
        AND(BOOLEAN),
        OR(BOOLEAN),
        NOT(UNARY_BOOLEAN),
        XOR(BOOLEAN),
        TO_EPOCHMILLIS(UNARY_TIME),
        TO_ISO8601(UNARY_TIME);

        /** Lookups over the operators. */
        companion object {
            /** Whether [op] takes only the source value, without an operand. */
            fun isUnary(op: AllowedOperation?): Boolean = op?.type?.startsWith(UNARY_PREFIX) == true
        }
    }

    /** The value types of [AllowedOperation.type]. */
    companion object {
        /** Operators on two numbers. */
        const val NUMERIC: String = "numeric"
        /** Operators on two strings. */
        const val STRING: String = "string"
        /** Operators on two booleans. */
        const val BOOLEAN: String = "boolean"
        /** Operators on one boolean. */
        const val UNARY_BOOLEAN: String = "unary_boolean"
        /** Operators on one date: an ISO-8601 string or epoch milliseconds. */
        const val UNARY_TIME: String = "unary_time"
        /** Prefix shared by the types of the operators that take no operand. */
        const val UNARY_PREFIX: String = "unary"
    }
}
