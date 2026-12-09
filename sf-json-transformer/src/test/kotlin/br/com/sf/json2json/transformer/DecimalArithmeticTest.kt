package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Decimals are computed as the decimal numbers written in the JSON, not as their binary
 * approximations, so `24 × 0.1` is `2.4` and not `2.4000000000000004`.
 */
@DisplayName("Decimal arithmetic")
class DecimalArithmeticTest {

    private val transformer = JsonTransformer()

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
    fun `multiplies a price by a tax rate without rounding noise`() {
        assertEquals(2.4, apply(24, "MUL", 0.1))
        assertEquals(6.48, apply(54.0, "MUL", 0.12))
    }

    @Test
    fun `adds two decimals exactly`() {
        assertEquals(0.3, apply(0.1, "ADD", 0.2))
    }

    @Test
    fun `subtracts a discount from a price exactly`() {
        assertEquals(0.9, apply(1.1, "RHS_SUB", 0.2))
    }

    @Test
    fun `divides decimals exactly`() {
        assertEquals(3.0, apply(0.3, "RHS_DIV", 0.1))
    }

    @Test
    fun `rounds a division that does not terminate to sixteen significant digits`() {
        assertEquals(3.333333333333333, apply(10, "RHS_DIV", 3))
        assertEquals(0.6666666666666667, apply(2.0, "RHS_DIV", 3))
    }

    @Test
    fun `keeps a decimal result as a Double`() {
        assertEquals(Double::class.javaObjectType, apply(24, "MUL", 0.1)?.javaClass)
    }
}
