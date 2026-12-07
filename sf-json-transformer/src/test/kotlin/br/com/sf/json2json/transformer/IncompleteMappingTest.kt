package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** A mapping missing what it needs is rejected by the validation, before any input is read. */
@DisplayName("Incomplete mappings")
class IncompleteMappingTest {

    private val transformer = JsonEntityTransformer()

    private fun rejection(mapping: PathMapping): String =
        assertThrows<TransformationSpecValidationException> {
                transformer.validate(TransformationModel(pathMappings = listOf(mapping)))
            }
            .message
            .orEmpty()

    @Test
    fun `rejects a mapping with neither a source nor a constant`() {
        val message = rejection(PathMapping(null, "$.r"))

        assertTrue("NO_SOURCE_VALUE_FOR_MAPPING" in message, message)
    }

    @Test
    fun `rejects an operand path without an operator`() {
        val mapping =
            PathMapping("$.a", "$.r", additionalTransform = SourceTransform(sourcePath = "$.b"))

        assertTrue("MISSING_OPERATOR" in rejection(mapping))
    }
}
