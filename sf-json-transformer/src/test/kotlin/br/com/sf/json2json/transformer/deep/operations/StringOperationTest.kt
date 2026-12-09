package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.concretePaths
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.indexesOf
import br.com.sf.json2json.transformer.deep.support.list
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll

@DisplayName("String operations on values 5 levels deep")
class StringOperationTest : DeepTransformationTest() {

    @Test
    fun `prepends and appends text to every account id`() {
        val ids = source.list("$ACCOUNTS.id")
        val result =
            transform(
                PathMapping(
                    "$ACCOUNTS.id",
                    "$.rhs[*]",
                    operation = op("CONCAT", "-x"),
                ),
                PathMapping(
                    "$ACCOUNTS.id",
                    "$.lhs[*]",
                    operation = op("PREPEND", "BR:"),
                ),
            )

        assertAll(
            { assertEquals(ids.map { "$it-x" }, result.find("$.rhs")) },
            { assertEquals(ids.map { "BR:$it" }, result.find("$.lhs")) },
        )
    }

    @Test
    fun `joins each account id with the currency of the same account`() {
        val result =
            transform(
                PathMapping(
                    "$ACCOUNTS.id",
                    "$.r[*].c[*].ci[*].b[*].a[*].label",
                    operation = op("CONCAT", operandPath = "$ACCOUNTS.currency"),
                ),
            )

        source.concretePaths("$ACCOUNTS.id").forEach { path ->
            val (r, c, ci, b, a) = indexesOf(path)
            val account = path.removeSuffix("['id']")
            val expected = source.read<String>(path) + source.read<String>("$account['currency']")
            assertEquals(expected, result.read<String>("$.r[$r].c[$c].ci[$ci].b[$b].a[$a].label"))
        }
    }
}
