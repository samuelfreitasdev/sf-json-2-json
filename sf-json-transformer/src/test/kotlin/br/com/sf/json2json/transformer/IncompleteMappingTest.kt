package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** A mapping missing what it needs is rejected by the validation, before any input is read. */
@DisplayName("Incomplete mappings")
class IncompleteMappingTest {

    private val transformer = JsonTransformer()

    private fun rejection(mapping: PathMapping): String =
        assertThrows<SpecValidationException> {
                transformer.validate(TransformationModel(pathMappings = listOf(mapping)))
            }
            .message
            .orEmpty()

    @Test
    fun `rejects a mapping with neither a source nor a constant`() {
        val message = rejection(PathMapping(null, "$.r"))

        assertTrue("MISSING_SOURCE" in message, message)
    }

    @Test
    fun `rejects a mapping with both a source and a constant`() {
        val mapping = PathMapping("$.a", "$.r", constant = 1)

        assertTrue("CONSTANT_WITH_SOURCE" in rejection(mapping))
    }

    @Test
    fun `rejects a constant that is a list`() {
        val mapping = PathMapping(null, "$.r", constant = listOf(1, 2))

        assertTrue("CONSTANT_NOT_SCALAR" in rejection(mapping))
    }

    @Test
    fun `rejects an operand that is an object`() {
        val mapping = PathMapping("$.a", "$.r", operation = Operation("ADD", mapOf("x" to 1)))

        assertTrue("CONSTANT_NOT_SCALAR" in rejection(mapping))
    }

    @Test
    fun `rejects an operation on a constant`() {
        val mapping = PathMapping(null, "$.r", operation = Operation("NOT"), constant = true)

        assertTrue("OPERATOR_WITHOUT_SOURCE" in rejection(mapping))
    }
}
