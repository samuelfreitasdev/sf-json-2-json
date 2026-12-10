package br.com.sf.json2json.transformer.internal.operator

import br.com.sf.json2json.transformer.Operator
import br.com.sf.json2json.transformer.ValueType
import java.time.Instant

/** The operators a spec can name, found by their name. */
internal class OperatorRegistry(operators: List<Operator>) {

    private val byName = operators.associateBy { it.name }

    init {
        val repeated = operators.groupBy { it.name }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "Operator names must be unique, repeated: $repeated" }
    }

    /** The operator called [name], or `null` when there is none. */
    operator fun get(name: String): Operator? = byName[name]

    /** Every operator, in the order they were given. */
    val all: List<Operator>
        get() = byName.values.toList()

    /** These operators followed by [more]. */
    operator fun plus(more: List<Operator>) = OperatorRegistry(byName.values + more)

    companion object {
        /** The operators the library ships with. */
        val builtIn: OperatorRegistry = OperatorRegistry(builtInOperators())

        private fun builtInOperators(): List<Operator> {
            val concat = Operator.binary("CONCAT", ValueType.TEXT) { a, b -> "$a$b" }
            val subtract =
                Operator.binary("SUBTRACT", ValueType.NUMBER) { a, b ->
                    Arithmetic.subtract(a as Number, b as Number)
                }
            val divide =
                Operator.binary("DIVIDE", ValueType.NUMBER) { a, b ->
                    require(!Arithmetic.isZero(b as Number)) { "Division by zero is not allowed" }
                    Arithmetic.divide(a as Number, b)
                }
            return listOf(
                concat,
                concat.swapped("PREPEND"),
                Operator.binary("ADD", ValueType.NUMBER) { a, b ->
                    Arithmetic.add(a as Number, b as Number)
                },
                subtract,
                subtract.swapped("SUBTRACT_FROM"),
                Operator.binary("MULTIPLY", ValueType.NUMBER) { a, b ->
                    Arithmetic.multiply(a as Number, b as Number)
                },
                divide,
                divide.swapped("DIVIDE_INTO"),
                Operator.binary("AND", ValueType.BOOLEAN) { a, b -> a as Boolean && b as Boolean },
                Operator.binary("OR", ValueType.BOOLEAN) { a, b -> a as Boolean || b as Boolean },
                Operator.binary("XOR", ValueType.BOOLEAN) { a, b ->
                    (a as Boolean) xor (b as Boolean)
                },
                Operator.unary("NOT", ValueType.BOOLEAN) { !(it as Boolean) },
                // Epoch milliseconds to a UTC instant (`2026-01-15T10:30:00Z`), and back.
                Operator.unary("TO_ISO_8601", ValueType.WHOLE_NUMBER) {
                    Instant.ofEpochMilli((it as Number).toLong()).toString()
                },
                Operator.unary("TO_EPOCH_MILLIS", ValueType.TEXT) {
                    val instant = runCatching { Instant.parse(it as String) }.getOrNull()
                    requireNotNull(instant) { "Value must be an ISO-8601 instant, got '$it'" }
                    instant.toEpochMilli()
                },
            )
        }
    }
}
