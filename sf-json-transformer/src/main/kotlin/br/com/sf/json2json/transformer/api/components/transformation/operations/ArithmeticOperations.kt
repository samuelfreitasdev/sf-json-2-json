package br.com.sf.json2json.transformer.api.components.transformation.operations

import br.com.sf.json2json.transformer.api.components.transformation.type.Arithmetic

/** Arithmetic operations for numeric values */
internal class AddOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for addition"
        }
        return Arithmetic.add(firstValue, secondValue)
    }
}

internal class SubtractOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for subtraction"
        }
        return Arithmetic.subtract(firstValue, secondValue)
    }
}

internal class MultiplyOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for multiplication"
        }
        return Arithmetic.multiply(firstValue, secondValue)
    }
}

internal class DivideOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for division"
        }
        require(!Arithmetic.isZero(secondValue)) { "Division by zero is not allowed" }
        return Arithmetic.divide(firstValue, secondValue)
    }
}
