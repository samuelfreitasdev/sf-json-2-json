package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** What the transformer creates on the way to a target. */
@DisplayName("Objects created for a target")
class TargetWritingTest {

    private val transformer = JsonEntityTransformer()

    private fun transform(input: Map<String, Any?>, mappings: List<PathMapping>) =
        transformer.transform(input, TransformationModel(pathMappings = mappings))

    @Test
    fun `keeps the keys of a created object in the order the mappings write them`() {
        val keys = (1..12).map { "k$it" }
        val output =
            transform(keys.associateWith { it }, keys.map { PathMapping("$.$it", "$.obj.$it") })

        assertEquals(keys, (output["obj"] as Map<*, *>).keys.toList())
    }

    @Test
    fun `keeps the key order of objects created inside lists`() {
        val keys = (1..12).map { "k$it" }
        val input = mapOf("items" to listOf(keys.associateWith { it }))
        val output =
            transform(input, keys.map { PathMapping("$.items[*].$it", "$.out[*].deep.$it") })

        val item = (output["out"] as List<*>).single() as Map<*, *>
        assertEquals(keys, (item["deep"] as Map<*, *>).keys.toList())
    }

    @Test
    fun `reports a list index written into an object as a transformation error`() {
        val mappings = listOf(PathMapping("$.a", "$.o.x"), PathMapping("$.a", "$.o[0]"))

        assertThrows<TransformationException> { transform(mapOf("a" to 1), mappings) }
    }

    @Test
    fun `reports a list index at the root of an object output as a transformation error`() {
        val mappings = listOf(PathMapping("$.a", "$.x"), PathMapping("$.a", "$[0]"))

        assertThrows<TransformationException> { transform(mapOf("a" to 1), mappings) }
    }
}
