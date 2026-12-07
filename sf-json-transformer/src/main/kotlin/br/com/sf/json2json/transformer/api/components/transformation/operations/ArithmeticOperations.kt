package br.com.sf.json2json.transformer.api.components.transformation.operations

import br.com.sf.json2json.transformer.api.components.transformation.type.NumberTypeResolver

/** Arithmetic operations for numeric values */
internal class AddOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for addition"
        }
        return NumberTypeResolver.performArithmetic(firstValue, secondValue) { a, b ->
            when {
                a is Int && b is Int -> a + b
                a is Long && b is Long -> a + b
                a is Float && b is Float -> a + b
                a is Double && b is Double -> a + b
                else -> a.toDouble() + b.toDouble()
            }
        }
    }
}

internal class SubtractOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for subtraction"
        }
        return NumberTypeResolver.performArithmetic(firstValue, secondValue) { a, b ->
            when {
                a is Int && b is Int -> a - b
                a is Long && b is Long -> a - b
                a is Float && b is Float -> a - b
                a is Double && b is Double -> a - b
                else -> a.toDouble() - b.toDouble()
            }
        }
    }
}

internal class MultiplyOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for multiplication"
        }
        return NumberTypeResolver.performArithmetic(firstValue, secondValue) { a, b ->
            when {
                a is Int && b is Int -> a * b
                a is Long && b is Long -> a * b
                a is Float && b is Float -> a * b
                a is Double && b is Double -> a * b
                else -> a.toDouble() * b.toDouble()
            }
        }
    }
}

internal class DivideOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Number && secondValue is Number) {
            "Both operands must be numbers for division"
        }
        require(secondValue.toDouble() != 0.0) { "Division by zero is not allowed" }
        return NumberTypeResolver.performArithmetic(firstValue, secondValue) { a, b ->
            when {
                // Whole numbers stay whole only when the division is exact: 10 / 4 is 2.5, not 2.
                a is Int && b is Int -> if (a % b == 0) a / b else a.toDouble() / b
                a is Long && b is Long -> if (a % b == 0L) a / b else a.toDouble() / b
                a is Float && b is Float -> a / b
                a is Double && b is Double -> a / b
                else -> a.toDouble() / b.toDouble()
            }
        }
    }
}
