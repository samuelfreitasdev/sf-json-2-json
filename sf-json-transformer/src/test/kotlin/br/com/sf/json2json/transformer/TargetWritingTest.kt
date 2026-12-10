package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** What the transformer creates on the way to a target. */
@DisplayName("Objects created for a target")
class TargetWritingTest {

    private val transformer = JsonTransformer()

    private fun transform(input: Map<String, Any?>, mappings: List<Mapping>) =
        transformer.transform(input, MappingSpec(mappings = mappings))

    @Test
    fun `keeps the keys of a created object in the order the mappings write them`() {
        val keys = (1..12).map { "k$it" }
        val output =
            transform(keys.associateWith { it }, keys.map { Mapping("$.$it", "$.obj.$it") })

        assertEquals(keys, (output["obj"] as Map<*, *>).keys.toList())
    }

    @Test
    fun `keeps the key order of objects created inside lists`() {
        val keys = (1..12).map { "k$it" }
        val input = mapOf("items" to listOf(keys.associateWith { it }))
        val output = transform(input, keys.map { Mapping("$.items[*].$it", "$.out[*].deep.$it") })

        val item = (output["out"] as List<*>).single() as Map<*, *>
        assertEquals(keys, (item["deep"] as Map<*, *>).keys.toList())
    }

    @Test
    fun `reports a list index written into an object as a transformation error`() {
        val mappings = listOf(Mapping("$.a", "$.o.x"), Mapping("$.a", "$.o[0]"))

        assertThrows<TransformationException> { transform(mapOf("a" to 1), mappings) }
    }

    @Test
    fun `reports a list index at the root of an object output as a transformation error`() {
        val mappings = listOf(Mapping("$.a", "$.x"), Mapping("$.a", "$[0]"))

        assertThrows<TransformationException> { transform(mapOf("a" to 1), mappings) }
    }
}
