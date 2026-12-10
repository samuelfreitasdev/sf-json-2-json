package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Keys that only bracket notation can name are read and written as they are, never dropped. */
@DisplayName("Keys with quotes, brackets, backslashes and spaces")
class QuotedKeyTest {

    private val transformer = JsonTransformer()

    private fun transform(input: String, vararg mappings: Mapping) =
        transformer.compile(MappingSpec(mappings = mappings.toList())).transform(input)

    @Test
    fun `writes a key with an apostrophe, escaped in single quotes or inside double quotes`() {
        val output =
            transform(
                """{ "v": 1 }""",
                Mapping("$.v", "$['it\\'s']"),
                Mapping("$.v", "$.nested[\"it's\"].deeper"),
            )

        assertEquals(mapOf("it's" to 1, "nested" to mapOf("it's" to mapOf("deeper" to 1))), output)
    }

    @Test
    fun `writes keys with a backslash or a closing bracket`() {
        val output =
            transform(
                """{ "v": 1 }""",
                Mapping("$.v", "$['back\\\\slash']"),
                Mapping("$.v", "$['a]b'].c"),
            )

        assertEquals(mapOf("back\\slash" to 1, "a]b" to mapOf("c" to 1)), output)
    }

    @Test
    fun `keeps the spaces inside keys of paths with wildcards`() {
        val output =
            transform(
                """{ "order lines": [ { "unit price": 1 }, { "unit price": 2 } ] }""",
                Mapping(
                    "$['order lines'][*]['unit price']",
                    "$[\"invoice lines\"][ * ]['net price']",
                ),
            )

        assertEquals(
            mapOf("invoice lines" to listOf(mapOf("net price" to 1), mapOf("net price" to 2))),
            output,
        )
    }

    @Test
    fun `reads back from the input every key it can write`() {
        val input = """{ "it's": 1, "back\\slash": 2, "a]b": 3, "a b": 4 }"""

        val output =
            transform(
                input,
                Mapping("$[\"it's\"]", "$.apostrophe"),
                Mapping("$['back\\\\slash']", "$.backslash"),
                Mapping("$['a]b']", "$.bracket"),
                Mapping("$['a b']", "$.space"),
            )

        assertEquals(
            mapOf("apostrophe" to 1, "backslash" to 2, "bracket" to 3, "space" to 4),
            output,
        )
    }
}
