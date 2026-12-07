package br.com.sf.json2json.transformer.deep.wildcards

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.list
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** What ends up in each target element: whole objects and fields merged from several rules. */
@DisplayName("Nested wildcard leaves")
class WildcardLeafTest : DeepTransformationTest() {

    @Test
    fun `copies whole account objects when the source leaf is an object`() {
        val result = transform(PathMapping(ACCOUNTS, "$.accounts[*]"))

        assertEquals(source.list(ACCOUNTS), result.find("$.accounts"))
    }

    @Test
    fun `merges fields from two rules into the same element of the target array`() {
        val result =
            transform(
                PathMapping("$ACCOUNTS.id", "$.a[*].id"),
                PathMapping("$ACCOUNTS.currency", "$.a[*].currency"),
            )

        val expected =
            source.list("$ACCOUNTS.id").zip(source.list("$ACCOUNTS.currency")).map { (id, cur) ->
                mapOf("id" to id, "currency" to cur)
            }
        assertEquals(expected, result.find("$.a"))
    }
}
