package br.com.sf.json2json.transformer.api.components.transformation.operator

import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Built-in operators")
class OperatorRegistryTest {

    private val operators = OperatorRegistry.builtIn

    private fun op(name: String) = requireNotNull(operators[name]) { "no operator $name" }

    @Test
    fun `knows every documented operator and no other`() {
        val documented =
            listOf(
                "LHS_STRING_CONCAT",
                "RHS_STRING_CONCAT",
                "ADD",
                "LHS_SUB",
                "RHS_SUB",
                "MUL",
                "LHS_DIV",
                "RHS_DIV",
                "AND",
                "OR",
                "XOR",
                "NOT",
                "TO_EPOCHMILLIS",
                "TO_ISO8601",
            )

        documented.forEach(::op)
        assertNull(operators["POW"])
    }

    @Test
    fun `takes no operand only for the boolean negation and the date conversions`() {
        val unary = listOf("NOT", "TO_EPOCHMILLIS", "TO_ISO8601")

        listOf("ADD", "LHS_SUB", "AND", "RHS_STRING_CONCAT").forEach {
            assertEquals(false, op(it).unary, it)
        }
        unary.forEach { assertEquals(true, op(it).unary, it) }
    }

    @Test
    fun `puts the operand first for the left-hand-side operators`() {
        assertEquals(7, op("RHS_SUB").apply(10, 3))
        assertEquals(-7, op("LHS_SUB").apply(10, 3))
        assertEquals(5, op("RHS_DIV").apply(10, 2))
        assertEquals(0.2, op("LHS_DIV").apply(10, 2))
        assertEquals("ab", op("RHS_STRING_CONCAT").apply("a", "b"))
        assertEquals("ba", op("LHS_STRING_CONCAT").apply("a", "b"))
    }

    @Test
    fun `converts between epoch milliseconds and ISO-8601 both ways`() {
        assertEquals("2026-01-15T10:30:00Z", op("TO_ISO8601").apply(1768473000000L, null))
        assertEquals(1768473000000L, op("TO_EPOCHMILLIS").apply("2026-01-15T10:30:00Z", null))
    }

    @Test
    fun `reports a text that is not an instant as a failed operation`() {
        val error = assertThrows<TransformationException> { op("TO_EPOCHMILLIS").apply("x", null) }

        assertEquals(
            "Operation TO_EPOCHMILLIS failed: Value must be an ISO-8601 instant, got 'x'",
            error.message,
        )
    }
}
