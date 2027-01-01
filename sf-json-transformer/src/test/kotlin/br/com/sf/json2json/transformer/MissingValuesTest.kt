package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import com.jayway.jsonpath.Option
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** What a mapping writes when a value or an operand is missing, or a list is empty. */
@DisplayName("Missing values, missing operands and empty lists")
class MissingValuesTest {

    private val transformer = JsonTransformer()

    private fun transform(input: Map<String, Any?>, vararg mappings: Mapping) =
        transformer.transform(input, MappingSpec(mappings = mappings.toList()))

    private fun times(source: String, target: String, operand: String) =
        Mapping(
            source,
            target,
            operation = Operation(operator = "MULTIPLY", operandPath = operand),
        )

    @Test
    fun `skips an operation whose operand path is missing, like a missing source`() {
        val output = transform(mapOf("a" to 2), times("$.a", "$.r", "$.missing"))

        assertEquals(emptyMap<String, Any?>(), output)
    }

    private val elements =
        mapOf("a" to listOf(mapOf("n" to 1), mapOf("n" to null), emptyMap(), mapOf("n" to 2)))

    private val eachElement = Mapping("$.a[*].n", "$.o[*].v")

    @Test
    fun `tells an explicit null from a missing field in each element of a list`() {
        val omitting = JsonTransformer.builder().nullValuePolicy(NullValuePolicy.OMIT).build()

        assertEquals(
            mapOf("o" to listOf(mapOf("v" to 1), mapOf("v" to null), emptyMap(), mapOf("v" to 2))),
            transform(elements, eachElement),
        )
        assertEquals(
            mapOf("o" to listOf(mapOf("v" to 1), emptyMap(), emptyMap(), mapOf("v" to 2))),
            omitting.transform(elements, MappingSpec(mappings = listOf(eachElement))),
        )
    }

    @Test
    fun `writes only the nulls that are there when a parent is null, missing or not an object`() {
        val parents =
            listOf(
                mapOf("b" to mapOf("n" to null)),
                mapOf("b" to null),
                emptyMap<String, Any>(),
                mapOf("b" to 7),
                mapOf("b" to listOf(1)),
                null,
                5,
                mapOf("b" to mapOf("n" to 1)),
            )

        val output = transform(mapOf("a" to parents), Mapping("$.a[*].b.n", "$.o[*].v"))

        val gaps = List(6) { emptyMap<String, Any?>() }
        assertEquals(mapOf("o" to listOf(mapOf("v" to null)) + gaps + mapOf("v" to 1)), output)
    }

    @Test
    fun `leaves out a missing field of a list element when JsonPath reads missing leaves as null`() {
        val leafToNull =
            JsonTransformer.builder()
                .configuration(
                    DefaultJsonPathConfiguration.configurationDefault()
                        .addOptions(Option.DEFAULT_PATH_LEAF_TO_NULL),
                )
                .build()

        assertEquals(
            mapOf("o" to listOf(mapOf("v" to 1), mapOf("v" to null), emptyMap(), mapOf("v" to 2))),
            leafToNull.transform(elements, MappingSpec(mappings = listOf(eachElement))),
        )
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
    fun `skips the elements of a parent whose operand is missing`() {
        val groups =
            listOf(
                mapOf("rate" to 2, "items" to listOf(mapOf("n" to 1), mapOf("n" to 3))),
                mapOf("items" to listOf(mapOf("n" to 5))),
                mapOf("rate" to 10, "items" to listOf(mapOf("n" to 7))),
            )
        val output =
            transform(mapOf("g" to groups), times("$.g[*].items[*].n", "$.r[*]", "$.g[*].rate"))

        assertEquals(mapOf("r" to listOf(2, 6, null, 70)), output)
    }

    @Test
    fun `copies an empty list like an empty object`() {
        val output =
            transform(
                mapOf("tags" to emptyList<Any>(), "o" to emptyMap<String, Any>()),
                Mapping("$.tags", "$.t"),
                Mapping("$.o", "$.p"),
            )

        assertEquals(mapOf("t" to emptyList<Any>(), "p" to emptyMap<String, Any>()), output)
    }

    @Test
    fun `writes nothing for a deep scan or a filter that matches nothing`() {
        val input = mapOf("items" to listOf(mapOf("n" to 1)))
        val output =
            transform(
                input,
                Mapping("$..missing", "$.a"),
                Mapping("$.items[?(@.n > 5)].n", "$.b[*]"),
            )

        assertEquals(emptyMap<String, Any?>(), output)
    }
}
