package br.com.sf.json2json.transformer.api.components.transformation.operations

/** Base interface for all transformation operations */
internal interface Operation {
    fun execute(firstValue: Any?, secondValue: Any?): Any?
}

/** Interface for unary operations that only require one operand */
internal interface UnaryOperation : Operation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any? = execute(firstValue)

    fun execute(value: Any?): Any?
}

/** Interface for binary operations that require two operands */
internal interface BinaryOperation : Operation
