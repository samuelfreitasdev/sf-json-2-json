package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.list
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Lookup tables on values 5 levels deep")
class LookupTableTest : DeepTransformationTest() {

    @Test
    fun `translates currencies with a lookup table and keeps unknown codes`() {
        val names = mapOf("BRL" to "Real", "USD" to "Dólar", "EUR" to "Euro")
        val table = LookupTable(tableName = "currencies", tableData = names)

        val result =
            transform(
                PathMapping("$ACCOUNTS.currency", "$.names[*]", lookupTable = "currencies"),
                lookupTables = listOf(table),
            )

        val currencies = source.list("$ACCOUNTS.currency")
        assertTrue(currencies.any { it !in names }, "fixture must have unknown currencies")
        assertEquals(currencies.map { names[it] ?: it }, result.find("$.names"))
    }

    @Test
    fun `translates a code into a number, a boolean or an object`() {
        val table =
            LookupTable(
                tableName = "codes",
                tableData = mapOf("A" to 10, "B" to true, "C" to mapOf("label" to "gold")),
            )

        val result =
            transform(
                PathMapping("$.codes[*]", "$.values[*]", lookupTable = "codes"),
                lookupTables = listOf(table),
                input = """{ "codes": ["A", "B", "C", "D"] }""",
            )

        assertEquals(listOf(10, true, mapOf("label" to "gold"), "D"), result.find("$.values"))
    }

    @Test
    fun `translates numeric and boolean codes by their text`() {
        val table =
            LookupTable(tableName = "levels", tableData = mapOf("1" to "low", "true" to "on"))

        val result =
            transform(
                PathMapping("$.level", "$.level", lookupTable = "levels"),
                PathMapping("$.enabled", "$.enabled", lookupTable = "levels"),
                lookupTables = listOf(table),
                input = """{ "level": 1, "enabled": true }""",
            )

        assertEquals("low", result.find("$.level"))
        assertEquals("on", result.find("$.enabled"))
    }
}
