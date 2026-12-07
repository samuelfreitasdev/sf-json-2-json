package br.com.sf.json2json.transformer.api.components.transformation.type

/** Handles type inference and conversion for numeric operations */
internal object NumberTypeResolver {

    private enum class NumericType(val code: String) {
        INTEGER("I"),
        LONG("L"),
        FLOAT("F"),
        DOUBLE("D"),
        SHORT("S"),
    }

    enum class InferredTypesCombo {
        II_I,
        IS_I,
        IL_L,
        LL_L,
        SS_S,
        SI_I,
        LI_L,
        LS_L,
        SL_L,
        IF_F,
        FI_F,
        FS_F,
        FL_F,
        SF_F,
        LF_F,
        FF_F,
        FD_D,
        DF_D,
        ID_D,
        DI_D,
        DS_D,
        DD_D,
        SD_D,
        LD_D,
        DL_D,
    }

    val inferredTypes: Map<String, String> =
        InferredTypesCombo.entries.map { it.name.split("_") }.associate { it[0] to it[1] }

    /** Determines the result type for operations between two numbers */
    fun getInferredType(a: Number, b: Number): String {
        val aType = extractTypeCode(a)
        val bType = extractTypeCode(b)
        val typeCombo = aType + bType

        return inferredTypes[typeCombo] ?: NumericType.DOUBLE.code
    }

    /** Performs arithmetic operation based on inferred type */
    fun performArithmetic(a: Number, b: Number, operation: ArithmeticOperation): Number {
        val inferredType = getInferredType(a, b)

        return when (inferredType) {
            NumericType.INTEGER.code -> operation.execute(a.toInt(), b.toInt())
            NumericType.LONG.code -> operation.execute(a.toLong(), b.toLong())
            NumericType.FLOAT.code -> operation.execute(a.toFloat(), b.toFloat())
            NumericType.DOUBLE.code,
            NumericType.SHORT.code -> operation.execute(a.toDouble(), b.toDouble())
            else -> operation.execute(a.toDouble(), b.toDouble())
        }
    }

    private fun extractTypeCode(number: Number): String {
        return when (number) {
            is Int -> NumericType.INTEGER.code
            is Long -> NumericType.LONG.code
            is Float -> NumericType.FLOAT.code
            is Double -> NumericType.DOUBLE.code
            is Short -> NumericType.SHORT.code
            else -> NumericType.DOUBLE.code
        }
    }

    /** Functional interface for arithmetic operations */
    fun interface ArithmeticOperation {
        fun execute(a: Number, b: Number): Number
    }
}
