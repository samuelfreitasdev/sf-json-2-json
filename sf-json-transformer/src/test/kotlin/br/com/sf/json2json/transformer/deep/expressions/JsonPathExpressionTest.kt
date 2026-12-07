package br.com.sf.json2json.transformer.deep.expressions

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.list
import br.com.sf.json2json.transformer.deep.support.numbers
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll

@DisplayName("JsonPath filters and functions over deep values")
class JsonPathExpressionTest : DeepTransformationTest() {

    @Test
    fun `maps the ids selected by a filter on balance`() {
        val result = transform(PathMapping("$..accounts[?(@.balance > 1000)].id", "$.rich"))

        val expected =
            source
                .read<List<Map<String, Any?>>>(ACCOUNTS)
                .filter { ((it["balance"] as Number?)?.toDouble() ?: 0.0) > 1000 }
                .map { it["id"] }
        assertEquals(expected, result.find("$.rich"))
    }

    @Test
    fun `spreads a recursive descent over balances into a wildcard target`() {
        val result = transform(PathMapping("$..balance", "$.balances[*]"))

        assertEquals(source.numbers("$ACCOUNTS.balance"), result.numbers("$.balances"))
    }

    @Test
    fun `writes sum, length and max computed over deep values`() {
        val branch = "$.bank.regions[0].countries[0].cities[0].branches[0].accounts"
        val counted = "$.bank.regions[0].countries[0].cities[1].branches[0].accounts"
        val result =
            transform(
                // `[*].balance.sum()` applies sum() per element in JsonPath; wrap the path instead
                PathMapping("$.sum($branch[*].balance)", "$.stats.l1.l2.l3.sum"),
                PathMapping("$counted.length()", "$.stats.l1.l2.l3.count"),
                PathMapping("$..balance.max()", "$.stats.l1.l2.l3.max"),
            )

        assertAll(
            {
                assertEquals(
                    source.numbers("$branch[*].balance").sum(),
                    (result.find("$.stats.l1.l2.l3.sum") as Number).toDouble(),
                )
            },
            {
                assertEquals(
                    source.list(counted).size,
                    (result.find("$.stats.l1.l2.l3.count") as Number).toInt(),
                )
            },
            {
                assertEquals(
                    source.numbers("$ACCOUNTS.balance").max(),
                    (result.find("$.stats.l1.l2.l3.max") as Number).toDouble(),
                )
            },
        )
    }

    @Test
    fun `writes to target keys that contain spaces and dots`() {
        val target = "$['out']['k 1']['k.2']['k3']['k4']['k5']"
        val result =
            transform(PathMapping("$['bank']['meta']['a b']['c.d']['x']['y']['z']", target))

        assertEquals("special", result.find(target))
    }
}
