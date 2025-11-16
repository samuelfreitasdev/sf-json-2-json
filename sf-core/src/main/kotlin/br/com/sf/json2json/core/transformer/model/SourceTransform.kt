package br.com.sf.json2json.core.transformer.model

/**
 * Captures a single additional Path OR Constant along with Operation to be performed on the Source
 * Value read from the Json Document.
 *
 * If a Constant Value is specified without Operator and the srcPath at the parent level is null
 * then effectively the constant is set as the value of the target path in the transformed document.
 */
data class SourceTransform(
    val operator: String? = null,
    val sourcePath: String? = null,
    val constantSourceValue: Any? = null,
) {
    enum class AllowedOperation(type: String) {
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
        TO_ISO8601(UNARY_TIME),
        ;

        val type: String?

        init {
            this.type = type
        }

        companion object {
            val allowedOperations: MutableSet<String?>?

            init {
                allowedOperations = HashSet<String?>()
                for (op in AllowedOperation.entries) {
                    allowedOperations.add(op.name)
                }
            }

            fun isUnary(op: AllowedOperation?): Boolean {
                if (op == null) {
                    return false
                }
                return op.type!!.startsWith(UNARY_PREFIX)
            }
        }
    }

    override fun toString(): String {
        return " AdditionalSource [operator = " +
            operator +
            ", sourcePath = " +
            sourcePath +
            ", constantSourceValue = " +
            constantSourceValue +
            "]"
    }

    companion object {
        const val NUMERIC: String = "numeric"
        const val STRING: String = "string"
        const val BOOLEAN: String = "boolean"
        const val UNARY_BOOLEAN: String = "unary_boolean"
        const val UNARY_TIME: String = "unary_time"
        const val UNARY_PREFIX: String = "unary"
    }
}
