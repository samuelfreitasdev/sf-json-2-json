package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonTransformer
import br.com.sf.json2json.transformer.api.domain.exception.SpecValidationException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("JsonTransformer facade")
class JsonTransformerTest {

    private val transformer = JsonTransformer()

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
            assertThrows<SpecValidationException> { transformer.transform(mapOf("a" to 1), model) }
        assertEquals(
            "UNKNOWN_OPERATOR: Operator 'FOO' is not a recognized operator.",
            error.message,
        )
    }

    @Test
    fun `validates a spec without an input`() {
        val unknown = SourceTransform(operator = "FOO", constantSourceValue = 1)
        val invalid =
            TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b", null, unknown)))

        transformer.validate(TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b"))))
        assertThrows<SpecValidationException> { transformer.validate(invalid) }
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

        assertThrows<IllegalArgumentException> { transformer.transform(42, model) }
        assertThrows<IllegalArgumentException> { transformer.transform("42", model) }
        assertThrows<IllegalArgumentException> { transformer.transform("not json", model) }
    }

    @Test
    fun `reads an input given as JSON text like the same input as a map`() {
        val model = TransformationModel(pathMappings = listOf(PathMapping("$.a.b", "$.r")))

        assertEquals(
            transformer.transform(mapOf("a" to mapOf("b" to 1)), model),
            transformer.transform("""{ "a": { "b": 1 } }""", model),
        )
    }

    @Test
    fun `leaves the input unchanged when the output reuses and extends its objects`() {
        val input = mapOf("items" to listOf(mutableMapOf<String, Any?>("id" to 1)))
        val model =
            TransformationModel(
                pathMappings =
                    listOf(
                        PathMapping("$.items[*]", "$.out[*]"),
                        PathMapping(
                            null,
                            "$.out[*].flag",
                            additionalTransform = SourceTransform(constantSourceValue = true),
                        ),
                    )
            )

        val output = transformer.transform(input, model)

        assertEquals(mapOf("out" to listOf(mapOf("id" to 1, "flag" to true))), output)
        assertEquals(mapOf("items" to listOf(mapOf("id" to 1))), input)
    }

    @Test
    fun `runs a compiled spec on several inputs`() {
        val spec =
            transformer.compile(
                TransformationModel(pathMappings = listOf(PathMapping("$.a", "$.b")))
            )

        assertEquals(mapOf("b" to 1), spec.transform(mapOf("a" to 1)))
        assertEquals(mapOf("b" to 2), spec.transform(mapOf("a" to 2)))
    }
}
