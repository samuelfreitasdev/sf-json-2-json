package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Decimals in JSON text keep every digit: a `Double` is used only when it holds them all. */
@DisplayName("Precision of decimals read from JSON text")
class DecimalPrecisionTest {

    private val transformer = JsonTransformer()

    private fun read(number: String, operation: Operation? = null): Any? {
        val spec = MappingSpec(mappings = listOf(Mapping("$.v", "$.v", operation = operation)))
        return transformer.transform("""{"v": $number}""", spec)["v"]
    }

    @Test
    fun `copies a decimal with more digits than a Double holds`() {
        assertEquals(BigDecimal("12345678901234567.89"), read("12345678901234567.89"))
        assertEquals(BigDecimal("1.00000000000000000001"), read("1.00000000000000000001"))
    }

    @Test
    fun `copies a number beyond the range of Double`() {
        assertEquals(BigDecimal("1e400"), read("1e400"))
        assertEquals(BigDecimal("1e-400"), read("1e-400"))
    }

    @Test
    fun `copies a short number too small for a Double to hold its digits`() {
        assertEquals(BigDecimal("1.234567e-320"), read("1.234567e-320"))
    }

    @Test
    fun `adds to a number beyond the range of Double`() {
        val result = read("1e400", Operation(operator = "ADD", operand = 0.01)) as BigDecimal

        assertEquals(0, (BigDecimal("1e400") + BigDecimal("0.01")).compareTo(result))
    }

    @Test
    fun `keeps a decimal that a Double holds as a Double`() {
        assertEquals(2.5, read("2.50"))
        assertEquals(0.1, read("0.1"))
        assertEquals(1000.0, read("1e3"))
    }

    @Test
    fun `keeps whole numbers as Int, Long or BigInteger`() {
        assertEquals(7, read("7"))
        assertEquals(4_000_000_000L, read("4000000000"))
        assertEquals("12345678901234567890".toBigInteger(), read("12345678901234567890"))
    }
}
