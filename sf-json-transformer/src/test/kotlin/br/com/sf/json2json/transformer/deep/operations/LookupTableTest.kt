package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TableData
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
        val table = LookupTable(TableData().apply { putAll(names) }, "currencies")

        val result =
            transform(
                PathMapping("$ACCOUNTS.currency", "$.names[*]", lookupTable = "currencies"),
                lookupTables = listOf(table),
            )

        val currencies = source.list("$ACCOUNTS.currency")
        assertTrue(currencies.any { it !in names }, "fixture must have unknown currencies")
        assertEquals(currencies.map { names[it] ?: it }, result.find("$.names"))
    }
}
