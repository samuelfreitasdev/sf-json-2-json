package br.com.sf.json2json.transformer

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Direct path reading must change how a wildcard path is read, never what comes out. */
class DirectPathReadingTest {

    private val usual = JsonTransformer()
    private val direct = JsonTransformer.builder().directPathReading(true).build()

    private val specs =
        listOf(
            """{"source":"$.a[*]","target":"$.o[*]"}""",
            """{"source":"$.a[*].b","target":"$.o[*].x"}""",
            """{"source":"$['a'][*]['b']","target":"$.o[*].x"}""",
            """{"source":"$.a[*].c[*].b","target":"$.o[*].y[*].x"}""",
            """{"source":"$.a[*].c[*].b","target":"$.all[*]"}""",
            """{"source":"$.a[*].c[0].b","target":"$.o[*].first"}""",
            """{"source":"$[*].b","target":"$.o[*].x"}""",
            """{"source":"$.a[*].b","target":"$.o[*].x",
                "operation":{"operator":"CONCAT","operandPath":"$.a[*].d"}}""",
        )

    @Test
    fun `gives the same output and trace as JsonPath for many shapes of input`() {
        val random = Random(42)
        repeat(1500) {
            val object_ = mapOf("a" to value(random, 0))
            val input: Any =
                if (it % 10 == 0) listOf(value(random, 2), value(random, 2)) else object_
            for (mapping in specs) {
                val spec = """{"mappings":[$mapping]}"""
                assertEquals(
                    outcome { usual.compile(spec).trace(input) },
                    outcome { direct.compile(spec).trace(input) },
                    "$mapping with $input",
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
                listOf("b", "c", "d")
                    .filter { random.nextInt(4) > 0 }
                    .associateWith { value(random, depth + 1) }
        }
}
