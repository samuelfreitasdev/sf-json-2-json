package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.core.transformer.model.TracedWrite
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Tracing what each mapping read and wrote")
class TransformationTraceTest {

    private val transformer = JsonTransformer()

    private val order =
        mapOf(
            "order" to
                mapOf(
                    "id" to "A-1",
                    "status" to "P",
                    "email" to null,
                    "items" to
                        listOf(
                            mapOf("sku" to "x", "price" to 2, "qty" to 3),
                            mapOf("price" to 5, "qty" to 1),
                            mapOf("sku" to "z", "price" to 1, "qty" to 4),
                        ),
                ),
        )

    private fun trace(
        vararg mappings: Mapping,
        lookups: Map<String, Map<String, Any?>?> = emptyMap(),
    ) = transformer.trace(order, MappingSpec(lookups, mappings.toList()))

    @Test
    fun `pairs a definite source with its target, both normalized`() {
        val traced = trace(Mapping("$.order.id", "$.invoice.number"))

        assertEquals(
            listOf(
                MappingTrace(
                    0,
                    listOf(TracedWrite(listOf("$['order']['id']"), "$['invoice']['number']")),
                ),
            ),
            traced.trace,
        )
    }

    @Test
    fun `pairs every element of a wildcard mapping at its own index, skipping the gaps`() {
        val traced = trace(Mapping("$.order.items[*].sku", "$.lines[*].code"))

        assertEquals(
            listOf(
                TracedWrite(listOf("$['order']['items'][0]['sku']"), "$['lines'][0]['code']"),
                TracedWrite(listOf("$['order']['items'][2]['sku']"), "$['lines'][2]['code']"),
            ),
            traced.trace.single().writes,
        )
    }

    @Test
    fun `pairs each value of a deep scan with the list element it was written to`() {
        val traced = trace(Mapping("$..sku", "$.skus[*]"))

        assertEquals(
            listOf(
                TracedWrite(listOf("$['order']['items'][0]['sku']"), "$['skus'][0]"),
                TracedWrite(listOf("$['order']['items'][2]['sku']"), "$['skus'][1]"),
            ),
            traced.trace.single().writes,
        )
    }

    @Test
    fun `traces a constant as a write with no source`() {
        val traced = trace(Mapping(null, "$.currency", constant = "BRL"))

        assertEquals(
            listOf(TracedWrite(emptyList(), "$['currency']")),
            traced.trace.single().writes,
        )
    }

    @Test
    fun `traces a constant filling a list once per element, at the constant's own index`() {
        val traced =
            trace(
                Mapping(null, "$.lines[*].currency", constant = "BRL"),
                Mapping("$.order.items[*].price", "$.lines[*].price"),
            )

        assertEquals(listOf(0, 1), traced.trace.map { it.index })
        assertEquals(
            (0..2).map { TracedWrite(emptyList(), "$['lines'][$it]['currency']") },
            traced.trace.first().writes,
        )
    }

    @Test
    fun `traces the other operand of an operation`() {
        val timesQty = Operation(operator = "MULTIPLY", operandPath = "$.order.items[*].qty")
        val traced = trace(Mapping("$.order.items[*].price", "$.totals[*]", null, timesQty))

        assertEquals(
            TracedWrite(
                listOf("$['order']['items'][1]['price']"),
                "$['totals'][1]",
                listOf("$['order']['items'][1]['qty']"),
            ),
            traced.trace.single().writes[1],
        )
    }

    @Test
    fun `traces every value a function reads`() {
        val traced = trace(Mapping("$.sum($.order.items[*].price)", "$.total"))

        assertEquals(
            listOf(
                TracedWrite(
                    listOf(
                        "$['order']['items'][0]['price']",
                        "$['order']['items'][1]['price']",
                        "$['order']['items'][2]['price']",
                    ),
                    "$['total']",
                ),
            ),
            traced.trace.single().writes,
        )
    }

    @Test
    fun `traces a lookup and an explicit null like any other value`() {
        val statuses = mapOf("statuses" to mapOf("P" to "PAID"))
        val traced =
            trace(
                Mapping("$.order.status", "$.status", "statuses"),
                Mapping("$.order.email", "$.email"),
                lookups = statuses,
            )

        assertEquals(
            listOf(
                MappingTrace(0, listOf(TracedWrite(listOf("$['order']['status']"), "$['status']"))),
                MappingTrace(1, listOf(TracedWrite(listOf("$['order']['email']"), "$['email']"))),
            ),
            traced.trace,
        )
        assertEquals(mapOf("status" to "PAID", "email" to null), traced.output)
    }

    @Test
    fun `keeps a mapping that matched nothing, with no writes, at its index`() {
        val traced = trace(Mapping("$.order.missing", "$.gone"), Mapping("$.order.id", "$.id"))

        assertEquals(listOf(0, 1), traced.trace.map { it.index })
        assertEquals(emptyList<TracedWrite>(), traced.trace[0].writes)
        assertEquals(mapOf("id" to "A-1"), traced.output)
    }
}
