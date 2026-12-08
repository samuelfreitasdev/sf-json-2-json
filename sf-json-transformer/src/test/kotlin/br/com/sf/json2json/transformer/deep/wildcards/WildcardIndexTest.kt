package br.com.sf.json2json.transformer.deep.wildcards

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.component6
import br.com.sf.json2json.transformer.deep.support.concretePaths
import br.com.sf.json2json.transformer.deep.support.indexesOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Targets with as many wildcards as the source: every index must be preserved. */
@DisplayName("Nested wildcards keeping every index")
class WildcardIndexTest : DeepTransformationTest() {

    @Test
    fun `maps 5 source wildcards to 5 target wildcards keeping every array index`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.r[*].c[*].ci[*].b[*].a[*].id"))

        assertSameAtIndexes("$ACCOUNTS.id", result) { (r, c, ci, b, a) ->
            "$.r[$r].c[$c].ci[$ci].b[$b].a[$a].id"
        }
    }

    @Test
    fun `keeps sibling indexes when an account has no balance`() {
        // pinned by scripts/generate_deep_bank.py: accounts[1] of this branch has no balance
        val pinned = "$.bank.regions[0].countries[0].cities[1].branches[0].accounts"
        assertFalse(source.read<Map<String, Any?>>("$pinned[1]").containsKey("balance"))

        val result =
            transform(PathMapping("$ACCOUNTS.balance", "$.r[*].c[*].ci[*].b[*].a[*].balance"))

        assertSameAtIndexes("$ACCOUNTS.balance", result) { (r, c, ci, b, a) ->
            "$.r[$r].c[$c].ci[$ci].b[$b].a[$a].balance"
        }
        val target = result.read<List<Map<String, Any?>>>("$.r[0].c[0].ci[1].b[0].a")
        assertFalse(target[1].containsKey("balance"), "expected no balance: ${target[1]}")
    }

    @Test
    fun `keeps item indexes on a single wildcard when an account has no balance`() {
        // pinned by scripts/generate_deep_bank.py: accounts[1] of this branch has no balance
        val accounts = "$.bank.regions[0].countries[0].cities[1].branches[0].accounts"

        val result = transform(PathMapping("$accounts[*].balance", "$.a[*].balance"))

        assertSameAtIndexes("$accounts[*].balance", result) { "$.a[${it.last()}].balance" }
        val target = result.read<List<Map<String, Any?>>>("$.a")
        assertEquals(source.read<List<Any?>>("$accounts").size, target.size)
        assertFalse(target[1].containsKey("balance"), "expected no balance: ${target[1]}")
    }

    @Test
    fun `leaves a null gap in a list of values when an account has no balance`() {
        val accounts = "$.bank.regions[0].countries[0].cities[1].branches[0].accounts"

        val result = transform(PathMapping("$accounts[*].balance", "$.balances[*]"))

        val expected = source.read<List<Map<String, Any?>>>(accounts).map { it["balance"] }
        assertEquals(expected, result.read<List<Any?>>("$.balances"))
    }

    @Test
    fun `applies an operation to each element of a single-wildcard list`() {
        val accounts = "$.bank.regions[0].countries[0].cities[1].branches[0].accounts"

        val result =
            transform(
                PathMapping(
                    "$accounts[*].balance",
                    "$.a[*].b",
                    additionalTransform = op("ADD", 10),
                ),
            )

        source.concretePaths("$accounts[*].balance").forEach { path ->
            val a = indexesOf(path).last()
            val expected = (source.read<Number>(path).toDouble() + 10)
            assertEquals(expected, result.read<Number>("$.a[$a].b").toDouble(), path)
        }
    }

    @Test
    fun `maps 6 wildcards ending in a tags array keeping every index`() {
        val result =
            transform(PathMapping("$ACCOUNTS.tags[*]", "$.r[*].c[*].ci[*].b[*].a[*].tags[*]"))

        assertSameAtIndexes("$ACCOUNTS.tags[*]", result) { (r, c, ci, b, a, t) ->
            "$.r[$r].c[$c].ci[$ci].b[$b].a[$a].tags[$t]"
        }
    }
}
