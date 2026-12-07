package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import java.math.BigDecimal
import java.math.BigInteger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Arithmetic gives the exact result: a whole number that outgrows its type moves to a wider one
 * (Int, Long, BigInteger) and a decimal that outgrows Double becomes a BigDecimal.
 */
@DisplayName("Numbers beyond Int, Long and Double")
class NumberRangeTest {

    private val transformer = JsonEntityTransformer()
    private val big = BigInteger("12345678901234567890")

    private fun apply(value: Number, operator: String, operand: Number): Any? {
        val mapping =
            PathMapping(
                "$.a",
                "$.r",
                additionalTransform =
                    SourceTransform(operator = operator, constantSourceValue = operand),
            )
        return transformer
            .transform(mapOf("a" to value), TransformationModel(pathMappings = listOf(mapping)))[
                "r"]
    }

    @Test
    fun `keeps small whole numbers as Int`() {
        assertEquals(3, apply(1, "ADD", 2))
    }

    @Test
    fun `adds two Ints past Int range into a Long`() {
        assertEquals(4_000_000_000L, apply(2_000_000_000, "ADD", 2_000_000_000))
    }

    @Test
    fun `subtracts two Ints past Int range into a Long`() {
        assertEquals(-4_000_000_000L, apply(-2_000_000_000, "RHS_SUB", 2_000_000_000))
    }

    @Test
    fun `multiplies two Ints past Int range into a Long`() {
        assertEquals(10_000_000_000L, apply(100_000, "MUL", 100_000))
    }

    @Test
    fun `adds past Long range into a BigInteger`() {
        assertEquals(
            BigInteger.valueOf(Long.MAX_VALUE) + BigInteger.ONE,
            apply(Long.MAX_VALUE, "ADD", 1),
        )
    }

    @Test
    fun `copies a whole number larger than Long`() {
        val output =
            transformer.transform(
                mapOf("a" to big),
                TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.r"))),
            )

        assertEquals(big, output["r"])
    }

    @Test
    fun `adds to a whole number larger than Long`() {
        assertEquals(big + BigInteger.ONE, apply(big, "ADD", 1))
    }

    @Test
    fun `divides a whole number larger than Long exactly`() {
        assertEquals(big, apply(big * BigInteger.TWO, "RHS_DIV", 2))
    }

    @Test
    fun `multiplies past Double range into a BigDecimal`() {
        val result = apply(1e308, "MUL", 10) as BigDecimal

        assertEquals(0, BigDecimal("1E+309").compareTo(result), "$result")
    }

    @Test
    fun `keeps a whole division that is not exact as a fraction`() {
        assertEquals(2.5, apply(10, "RHS_DIV", 4))
    }
}
