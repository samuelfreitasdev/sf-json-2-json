package br.com.sf.json2json.transformer

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper

/**
 * Only what the mappings read of a `Map` input is copied. Text input is parsed whole, so both must
 * give the same result.
 */
class CopiedInputTest {

    private val transformer = JsonTransformer()
    private val mapper = ObjectMapper()

    private val specs =
        listOf(
            """{"source":"$.a","target":"$.o"}""",
            """{"source":"$.a.b","target":"$.o"}""",
            """{"source":"$.a[0]","target":"$.o"}""",
            """{"source":"$.a[1].b","target":"$.o"}""",
            """{"source":"$.a[*].b","target":"$.o[*].x"}""",
            """{"source":"$[*].b","target":"$.o[*].x"}""",
            """{"source":"$.a[*].c[*].b","target":"$.o[*].y[*].x"}""",
            """{"source":"$.a.b","target":"$.o"},{"source":"$.a[*].c","target":"$.p[*]"}""",
            """{"source":"$.a[*].c","target":"$.o[*]"},{"source":"$.a[*]","target":"$.p[*]"}""",
            """{"source":"$.a[*].b","target":"$.o[*].x",
                "operation":{"operator":"CONCAT","operandPath":"$.d"}}""",
        )

    @Test
    fun `gives the same result for a Map as for its JSON text`() {
        val random = Random(42)
        repeat(1000) {
            val input =
                if (it % 10 == 0) listOf(value(random, 2), value(random, 2))
                else mapOf("a" to value(random, 0), "d" to value(random, 2))
            val text = mapper.writeValueAsString(input)
            for (mappings in specs) {
                val spec = transformer.compile("""{"mappings":[$mappings]}""")
                assertEquals(
                    outcome { spec.transform(text) },
                    outcome { spec.transform(input) },
                    "$mappings with $text",
                )
            }
        }
    }

    private fun outcome(run: () -> Any): Any =
        runCatching(run).getOrElse { "${it::class.simpleName}: ${it.message}" }

    /** Objects, lists, scalars and nulls, with the fields the specs read sometimes missing. */
    private fun value(random: Random, depth: Int): Any? =
        when (random.nextInt(if (depth > 3) 3 else 10)) {
            0 -> null
            1 -> "t${random.nextInt(9)}"
            2 -> random.nextInt(9)
            in 3..5 -> List(random.nextInt(4)) { value(random, depth + 1) }
            else ->
                listOf("b", "c", "e")
                    .filter { random.nextInt(4) > 0 }
                    .associateWith { value(random, depth + 1) }
        }
}
