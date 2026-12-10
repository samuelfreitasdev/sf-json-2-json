package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.list
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Lookups on values 5 levels deep")
class LookupTest : DeepTransformationTest() {

    @Test
    fun `translates currencies with a lookup and keeps unknown codes`() {
        val names = mapOf("BRL" to "Real", "USD" to "Dólar", "EUR" to "Euro")
        val table = mapOf("currencies" to names)

        val result =
            transform(
                Mapping("$ACCOUNTS.currency", "$.names[*]", lookup = "currencies"),
                lookups = table,
            )

        val currencies = source.list("$ACCOUNTS.currency")
        assertTrue(currencies.any { it !in names }, "fixture must have unknown currencies")
        assertEquals(currencies.map { names[it] ?: it }, result.find("$.names"))
    }

    @Test
    fun `translates a code into a number, a boolean or an object`() {
        val table = mapOf("codes" to mapOf("A" to 10, "B" to true, "C" to mapOf("label" to "gold")))

        val result =
            transform(
                Mapping("$.codes[*]", "$.values[*]", lookup = "codes"),
                lookups = table,
                input = """{ "codes": ["A", "B", "C", "D"] }""",
            )

        assertEquals(listOf(10, true, mapOf("label" to "gold"), "D"), result.find("$.values"))
    }

    @Test
    fun `translates numeric and boolean codes by their text`() {
        val table = mapOf("levels" to mapOf("1" to "low", "true" to "on"))

        val result =
            transform(
                Mapping("$.level", "$.level", lookup = "levels"),
                Mapping("$.enabled", "$.enabled", lookup = "levels"),
                lookups = table,
                input = """{ "level": 1, "enabled": true }""",
            )

        assertEquals("low", result.find("$.level"))
        assertEquals("on", result.find("$.enabled"))
    }

    @Test
    fun `translates a code into null when the spec text maps it to null`() {
        val result =
            transform(
                Mapping("$.codes[*]", "$.values[*]", lookup = "codes"),
                lookups = mapOf("codes" to mapOf("A" to 1, "X" to null)),
                input = """{ "codes": ["A", "X"] }""",
            )

        assertEquals(listOf(1, null), result.find("$.values"))
    }
}
