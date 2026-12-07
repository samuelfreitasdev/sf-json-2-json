package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("JsonEntityTransformer facade")
class JsonEntityTransformerTest {

    private val transformer = JsonEntityTransformer()

    @Test
    fun `transforms an input whose root is an array`() {
        val model = TransformationModel(pathMappings = listOf(PathMapping("$[*].n", "$.r[*].n")))

        val output = transformer.transform(listOf(mapOf("n" to 1), mapOf("n" to 2)), model)

        assertEquals(mapOf("r" to listOf(mapOf("n" to 1), mapOf("n" to 2))), output)
    }

    @Test
    fun `writes an explicit null from the input`() {
        val model = TransformationModel(pathMappings = listOf(PathMapping("$.email", "$.contact")))

        val output = transformer.transform(mapOf("email" to null), model)

        assertEquals(mapOf("contact" to null), output)
    }

    @Test
    fun `writes constants from an empty input object`() {
        val constant = SourceTransform(constantSourceValue = "fixed")
        val model =
            TransformationModel(pathMappings = listOf(PathMapping(null, "$.k", null, constant)))

        assertEquals(mapOf("k" to "fixed"), transformer.transform(emptyMap<String, Any?>(), model))
    }

    @Test
    fun `surfaces an invalid spec as the library's validation error, one line per problem`() {
        val unknown = SourceTransform(operator = "FOO", constantSourceValue = 1)
        val model =
            TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b", null, unknown)))

        val error =
            assertThrows<TransformationSpecValidationException> {
                transformer.transform(mapOf("a" to 1), model)
            }
        assertEquals(
            "INVALID_OPERATOR: Operator 'FOO' is not a recognized operator.",
            error.message,
        )
    }

    @Test
    fun `validates a spec without an input`() {
        val unknown = SourceTransform(operator = "FOO", constantSourceValue = 1)
        val invalid =
            TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b", null, unknown)))

        transformer.validate(TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b"))))
        assertThrows<TransformationSpecValidationException> { transformer.validate(invalid) }
    }

    @Test
    fun `surfaces a failing mapping as the library's transformation error`() {
        val byZero = SourceTransform(operator = "RHS_DIV", constantSourceValue = 0)
        val model =
            TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b", null, byZero)))

        assertThrows<TransformationException> { transformer.transform(mapOf("a" to 1), model) }
    }

    @Test
    fun `surfaces an unknown JsonPath function as the library's transformation error`() {
        val model =
            TransformationModel(pathMappings = listOf(PathMapping("$.summ($.a[*])", "$.total")))

        val error =
            assertThrows<TransformationException> {
                transformer.transform(mapOf("a" to listOf(1, 2)), model)
            }
        assertTrue(error.message!!.startsWith("Source JsonPath '$.summ($.a[*])' could not be read"))
    }

    @Test
    fun `surfaces a target below a text value as the library's transformation error`() {
        val model =
            TransformationModel(
                pathMappings =
                    listOf(
                        PathMapping("$.name", "$.customer"),
                        PathMapping("$.id", "$.customer.ids.first"),
                    )
            )

        assertThrows<TransformationException> {
            transformer.transform(mapOf("name" to "Ana", "id" to 1), model)
        }
    }

    @Test
    fun `rejects an input that is neither an object nor an array`() {
        val model = TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b")))

        assertThrows<IllegalArgumentException> { transformer.transform("text", model) }
    }
}
