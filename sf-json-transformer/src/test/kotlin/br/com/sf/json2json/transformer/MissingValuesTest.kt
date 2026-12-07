package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** What a mapping writes when an operand is missing or a list is empty. */
@DisplayName("Missing operands and empty lists")
class MissingValuesTest {

    private val transformer = JsonEntityTransformer()

    private fun transform(input: Map<String, Any?>, vararg mappings: PathMapping) =
        transformer.transform(input, TransformationModel(pathMappings = mappings.toList()))

    private fun times(source: String, target: String, operand: String) =
        PathMapping(
            source,
            target,
            additionalTransform = SourceTransform(operator = "MUL", sourcePath = operand),
        )

    @Test
    fun `skips an operation whose operand path is missing, like a missing source`() {
        val output = transform(mapOf("a" to 2), times("$.a", "$.r", "$.missing"))

        assertEquals(emptyMap<String, Any?>(), output)
    }

    @Test
    fun `leaves a gap for the element whose operand is missing`() {
        val items =
            listOf(
                mapOf("price" to 10, "qty" to 2),
                mapOf("price" to 5),
                mapOf("price" to 3, "qty" to 10),
            )
        val output =
            transform(
                mapOf("items" to items),
                times("$.items[*].price", "$.r[*]", "$.items[*].qty"),
            )

        assertEquals(mapOf("r" to listOf(20, null, 30)), output)
    }

    @Test
    fun `copies an empty list like an empty object`() {
        val output =
            transform(
                mapOf("tags" to emptyList<Any>(), "o" to emptyMap<String, Any>()),
                PathMapping("$.tags", "$.t"),
                PathMapping("$.o", "$.p"),
            )

        assertEquals(mapOf("t" to emptyList<Any>(), "p" to emptyMap<String, Any>()), output)
    }

    @Test
    fun `writes nothing for a deep scan or a filter that matches nothing`() {
        val input = mapOf("items" to listOf(mapOf("n" to 1)))
        val output =
            transform(
                input,
                PathMapping("$..missing", "$.a"),
                PathMapping("$.items[?(@.n > 5)].n", "$.b[*]"),
            )

        assertEquals(emptyMap<String, Any?>(), output)
    }
}
