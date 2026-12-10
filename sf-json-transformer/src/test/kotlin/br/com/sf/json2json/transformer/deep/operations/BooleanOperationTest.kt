package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import br.com.sf.json2json.transformer.deep.support.list
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll

@DisplayName("Boolean operations on values 5 levels deep")
class BooleanOperationTest : DeepTransformationTest() {

    @Test
    fun `applies AND, OR, XOR and NOT to every active flag`() {
        val a = "$ACCOUNTS.active"
        val active = source.list(a).map { it as Boolean }
        val result =
            transform(
                Mapping(a, "$.and[*]", operation = op("AND", false)),
                Mapping(a, "$.or[*]", operation = op("OR", true)),
                Mapping(a, "$.xor[*]", operation = op("XOR", true)),
                Mapping(a, "$.not[*]", operation = op("NOT")),
            )

        assertAll(
            { assertEquals(active.map { false }, result.find("$.and")) },
            { assertEquals(active.map { true }, result.find("$.or")) },
            { assertEquals(active.map { !it }, result.find("$.xor")) },
            { assertEquals(active.map { !it }, result.find("$.not")) },
        )
    }
}
