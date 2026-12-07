package br.com.sf.json2json.transformer.deep.integration

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import com.fasterxml.jackson.module.kotlin.readValue
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("JsonEntityTransformer facade with deep paths")
class EntityTransformerFacadeTest : DeepTransformationTest() {

    @Test
    fun `runs a 5-wildcard mapping end to end through JsonEntityTransformer`() {
        val input: Map<String, Any?> = mapper.readValue(deepBank)
        val model =
            TransformationModel(
                pathMappings = listOf(PathMapping("$ACCOUNTS.id", "$.r[*].c[*].ci[*].b[*].a[*].id"))
            )

        val output = JsonEntityTransformer().transform(input, model)

        assertSameAtIndexes("$ACCOUNTS.id", JsonPath.parse(output, configuration)) {
            (r, c, ci, b, a) ->
            "$.r[$r].c[$c].ci[$ci].b[$b].a[$a].id"
        }
    }
}
