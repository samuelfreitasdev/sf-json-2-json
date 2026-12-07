package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** An operation on a source that reads a list applies to each element, as a lookup does. */
@DisplayName("Operations on deep scans, filters and lists")
class OperationOnListTest {

    private val transformer = JsonEntityTransformer()

    private val input =
        mapOf(
            "orders" to
                listOf(
                    mapOf("n" to 1, "items" to listOf(mapOf("n" to 2))),
                    mapOf("n" to 3, "code" to "a"),
                ),
            "tags" to listOf("x", "y"),
        )

    private fun plusOne(source: String, target: String) =
        PathMapping(
            source,
            target,
            additionalTransform = SourceTransform(operator = "ADD", constantSourceValue = 1),
        )

    private fun transform(vararg mappings: PathMapping, tables: List<LookupTable> = emptyList()) =
        transformer.transform(
            input,
            TransformationModel(pathMappings = mappings.toList(), lookupTables = tables),
        )

    @Test
    fun `adds to every value a deep scan finds`() {
        val output = transform(plusOne("$..n", "$.r[*]"))

        assertEquals(mapOf("r" to listOf(2, 3, 4)), output)
    }

    @Test
    fun `adds to every value a filter finds`() {
        val output = transform(plusOne("$.orders[?(@.n > 2)].n", "$.r[*]"))

        assertEquals(mapOf("r" to listOf(4)), output)
    }

    @Test
    fun `applies an operation to every element of a list read at a definite path`() {
        val mapping =
            PathMapping(
                "$.tags",
                "$.r",
                additionalTransform =
                    SourceTransform(operator = "RHS_STRING_CONCAT", constantSourceValue = "!"),
            )

        assertEquals(mapOf("r" to listOf("x!", "y!")), transform(mapping))
    }

    @Test
    fun `translates and then operates on each element of a deep scan`() {
        val table = LookupTable("codes", mapOf("a" to 10))
        val mapping =
            PathMapping(
                "$..code",
                "$.r[*]",
                lookupTable = "codes",
                additionalTransform = SourceTransform(operator = "ADD", constantSourceValue = 1),
            )

        assertEquals(mapOf("r" to listOf(11)), transform(mapping, tables = listOf(table)))
    }
}
