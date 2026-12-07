package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** The error says which type the operator expects and which type the value had. */
class OperandTypeErrorTest {

    private val transformer = JsonEntityTransformer()

    private fun errorOf(
        input: Map<String, Any?>,
        operator: String,
        constant: Any? = null,
    ): String? {
        val spec =
            TransformationModel(
                pathMappings =
                    listOf(
                        PathMapping(
                            source = "$.value",
                            target = "$.result",
                            additionalTransform =
                                SourceTransform(operator, constantSourceValue = constant),
                        )
                    )
            )
        return assertThrows<TransformationException> { transformer.transform(input, spec) }.message
    }

    @Test
    fun `says a number was expected when a text value is multiplied`() {
        assertEquals(
            "Invalid operator 'MUL', expected 'numeric' but found 'string'.",
            errorOf(mapOf("value" to "abc"), "MUL", 2),
        )
    }

    @Test
    fun `says a text was expected when a number is concatenated`() {
        assertEquals(
            "Invalid operator 'LHS_STRING_CONCAT', expected 'string' but found 'numeric'.",
            errorOf(mapOf("value" to 3), "LHS_STRING_CONCAT", "Dear "),
        )
    }

    @Test
    fun `says a number was expected when a boolean is added`() {
        assertEquals(
            "Invalid operator 'ADD', expected 'numeric' but found 'boolean'.",
            errorOf(mapOf("value" to true), "ADD", 1),
        )
    }

    @Test
    fun `says a number was expected when the operand of a product is a text`() {
        assertEquals(
            "Invalid operator 'MUL', expected 'numeric' but found 'string'.",
            errorOf(mapOf("value" to 3), "MUL", "x"),
        )
    }

    @Test
    fun `says a boolean was expected when a number is negated`() {
        assertEquals(
            "Invalid operator 'NOT', expected 'boolean' but found 'numeric'.",
            errorOf(mapOf("value" to 3), "NOT"),
        )
    }

    @Test
    fun `says a whole number was expected when a boolean is converted to a date`() {
        assertEquals(
            "Invalid operator 'TO_ISO8601', expected 'whole number' but found 'boolean'.",
            errorOf(mapOf("value" to true), "TO_ISO8601"),
        )
    }

    @Test
    fun `says a whole number was expected when a decimal epoch is converted to a date`() {
        assertEquals(
            "Invalid operator 'TO_ISO8601', expected 'whole number' but found 'numeric'.",
            errorOf(mapOf("value" to 1.5), "TO_ISO8601"),
        )
    }

    @Test
    fun `says a whole number was expected when a text is converted to a date`() {
        assertEquals(
            "Invalid operator 'TO_ISO8601', expected 'whole number' but found 'string'.",
            errorOf(mapOf("value" to "x"), "TO_ISO8601"),
        )
    }

    @Test
    fun `says a text was expected when a number is converted to epoch milliseconds`() {
        assertEquals(
            "Invalid operator 'TO_EPOCHMILLIS', expected 'string' but found 'numeric'.",
            errorOf(mapOf("value" to 10), "TO_EPOCHMILLIS"),
        )
    }
}
