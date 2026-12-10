package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** An operation on a source that reads a list applies to each element, as a lookup does. */
@DisplayName("Operations on deep scans, filters and lists")
class OperationOnListTest {

    private val transformer = JsonTransformer()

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
        Mapping(
            source,
            target,
            operation = Operation(operator = "ADD", operand = 1),
        )

    private fun transform(
        vararg mappings: Mapping,
        tables: Map<String, Map<String, Any?>?> = emptyMap(),
    ) =
        transformer.transform(
            input,
            MappingSpec(mappings = mappings.toList(), lookups = tables),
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
            Mapping(
                "$.tags",
                "$.r",
                operation = Operation(operator = "CONCAT", operand = "!"),
            )

        assertEquals(mapOf("r" to listOf("x!", "y!")), transform(mapping))
    }

    @Test
    fun `translates and then operates on each element of a deep scan`() {
        val table = mapOf("codes" to mapOf("a" to 10))
        val mapping =
            Mapping(
                "$..code",
                "$.r[*]",
                lookup = "codes",
                operation = Operation(operator = "ADD", operand = 1),
            )

        assertEquals(mapOf("r" to listOf(11)), transform(mapping, tables = table))
    }

    @Test
    fun `rejects an operand path with more wildcards than its source`() {
        val error =
            assertThrows<SpecValidationException> {
                transformer.compile(
                    MappingSpec(
                        mappings =
                            listOf(
                                Mapping(
                                    "$.l[*]",
                                    "$.r[*]",
                                    operation =
                                        Operation(operator = "ADD", operandPath = "$.k[*].m[*]"),
                                ),
                                Mapping(
                                    "$.a",
                                    "$.b",
                                    operation = Operation(operator = "ADD", operandPath = "$.l[*]"),
                                ),
                            ),
                    ),
                )
            }

        assertEquals(
            listOf(ErrorCode.OPERAND_HAS_MORE_WILDCARDS, ErrorCode.OPERAND_HAS_MORE_WILDCARDS),
            error.errors.map { it.code },
        )
    }
}
