package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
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
                    additionalTransform = op("RHS_STRING_CONCAT", "-x"),
                ),
                PathMapping(
                    "$ACCOUNTS.id",
                    "$.lhs[*]",
                    additionalTransform = op("LHS_STRING_CONCAT", "BR:"),
                ),
            )

        assertAll(
            { assertEquals(ids.map { "$it-x" }, result.find("$.rhs")) },
            { assertEquals(ids.map { "BR:$it" }, result.find("$.lhs")) },
        )
    }
}
