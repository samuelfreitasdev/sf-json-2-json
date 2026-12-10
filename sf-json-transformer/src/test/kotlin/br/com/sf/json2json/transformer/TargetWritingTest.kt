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
    fun `writes into a list element that an earlier mapping left as a null gap`() {
        val mappings = listOf(Mapping("$.a", "$.out[1]"), Mapping("$.b", "$.out[0].name"))

        val output = transform(mapOf("a" to 1, "b" to "x"), mappings)

        assertEquals(listOf(mapOf("name" to "x"), 1), output["out"])
    }

    @Test
    fun `creates a list inside a list for a target with consecutive indexes`() {
        val output = transform(mapOf("a" to 1), listOf(Mapping("$.a", "$.grid[1][2].v")))

        assertEquals(
            listOf(
                emptyList<Any?>(),
                listOf(emptyMap<String, Any?>(), emptyMap(), mapOf("v" to 1)),
            ),
            output["grid"],
        )
    }

    @Test
    fun `reports a list index written into an object as a transformation error`() {
        val mappings = listOf(Mapping("$.a", "$.o.x"), Mapping("$.a", "$.o[0]"))

        assertThrows<TransformationException> { transform(mapOf("a" to 1), mappings) }
    }
}
