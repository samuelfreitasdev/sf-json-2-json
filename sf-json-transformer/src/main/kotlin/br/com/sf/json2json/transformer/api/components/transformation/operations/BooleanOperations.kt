package br.com.sf.json2json.transformer.api.components.transformation.operations

/** Boolean operations */
internal class AndOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Boolean && secondValue is Boolean) {
            "Both operands must be boolean for AND operation"
        }
        return firstValue && secondValue
    }
}

internal class OrOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Boolean && secondValue is Boolean) {
            "Both operands must be boolean for OR operation"
        }
        return firstValue || secondValue
    }
}

internal class XorOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        require(firstValue is Boolean && secondValue is Boolean) {
            "Both operands must be boolean for XOR operation"
        }
        return firstValue xor secondValue
    }
}

internal class NotOperation : UnaryOperation {
    override fun execute(value: Any?): Any {
        require(value is Boolean) { "Operand must be boolean for NOT operation" }
        return !value
    }
}
