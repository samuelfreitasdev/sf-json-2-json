package br.com.sf.json2json.transformer.deep.wildcards

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.CITIES
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.COUNTRIES
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.REGIONS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.concretePaths
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.indexesOf
import br.com.sf.json2json.transformer.deep.support.list
import br.com.sf.json2json.transformer.deep.support.numbers
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Targets with fewer wildcards than the source: the innermost levels are flattened. */
@DisplayName("Nested wildcards flattened into fewer levels")
class WildcardFlatteningTest : DeepTransformationTest() {

    @Test
    fun `merges branches and accounts into one list per city when the target has 4 wildcards`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.r[*].c[*].ci[*].a[*].id"))

        assertGrouped(CITIES, "branches[*].accounts[*].id", result) { (r, c, ci) ->
            "$.r[$r].c[$c].ci[$ci].a[*].id"
        }
    }

    @Test
    fun `merges everything below each country into one list when the target has 3 wildcards`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.r[*].c[*].a[*].id"))

        assertGrouped(COUNTRIES, "cities[*].branches[*].accounts[*].id", result) { (r, c) ->
            "$.r[$r].c[$c].a[*].id"
        }
    }

    @Test
    fun `merges everything below each region into one list when the target has 2 wildcards`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.r[*].a[*].id"))

        assertGrouped(REGIONS, "countries[*].cities[*].branches[*].accounts[*].id", result) { (r) ->
            "$.r[$r].a[*].id"
        }
    }

    @Test
    fun `flattens all accounts into one list in document order when the target has 1 wildcard`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.a[*].id"))

        assertEquals(source.list("$ACCOUNTS.id"), result.read<List<String>>("$.a[*].id"))
    }

    @Test
    fun `builds gap-free lists when sibling arrays have different sizes`() {
        val result = transform(PathMapping("$ACCOUNTS.id", "$.r[*].c[*].a[*].id"))

        val problems =
            source.concretePaths(COUNTRIES).mapNotNull { country ->
                val (r, c) = indexesOf(country)
                val expected = source.list("$country.cities[*].branches[*].accounts[*].id")
                val actual = result.find("$.r[$r].c[$c].a") as List<*>? ?: emptyList<Any?>()
                val ok =
                    actual.size == expected.size &&
                        actual.all { it is Map<*, *> && it.containsKey("id") }
                if (ok) null else "r=$r c=$c expected ${expected.size} items, got $actual"
            }
        assertTrue(problems.isEmpty(), problems.take(5).joinToString("\n"))
    }

    @Test
    fun `leaves no empty objects behind for empty arrays in the middle of the tree`() {
        // pinned by scripts/generate_deep_bank.py
        assertTrue(
            source.list("$.bank.regions[0].countries[1].cities[0].branches[0].accounts").isEmpty(),
        )
        assertTrue(source.list("$.bank.regions[1].countries[0].cities[0].branches").isEmpty())

        val result = transform(PathMapping("$ACCOUNTS.id", "$.a[*].id"))

        val flat = result.read<List<Any?>>("$.a")
        assertEquals(source.list(ACCOUNTS).size, flat.size)
        assertTrue(
            flat.all { it is Map<*, *> && it.isNotEmpty() },
            "junk found: ${flat.filter { it !is Map<*, *> || it.isEmpty() }.take(5)}",
        )
    }

    @Test
    fun `drops accounts without balance when flattening balances`() {
        val result = transform(PathMapping("$ACCOUNTS.balance", "$.balances[*]"))

        assertEquals(source.numbers("$ACCOUNTS.balance"), result.numbers("$.balances"))
    }

    @Test
    fun `flattens the tags of every account into one list`() {
        val result = transform(PathMapping("$ACCOUNTS.tags[*]", "$.tags[*]"))

        assertEquals(source.list("$ACCOUNTS.tags[*]"), result.find("$.tags"))
    }
}
