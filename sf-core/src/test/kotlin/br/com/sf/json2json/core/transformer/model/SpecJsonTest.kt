package br.com.sf.json2json.core.transformer.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue

/** The spec JSON users write maps to the model and back without losing anything. */
class SpecJsonTest {

    private val mapper = jacksonObjectMapper()

    @Test
    fun `reads every field of a spec`() {
        val json =
            """
            {
              "lookups": {
                "codes": { "A": 10, "B": true, "C": { "label": "gold" } }
              },
              "mappings": [
                { "source": "$.code", "target": "$.value", "lookup": "codes" },
                {
                  "source": "$.price",
                  "target": "$.total",
                  "operation": { "operator": "MULTIPLY", "operandPath": "$.qty" }
                },
                { "target": "$.currency", "constant": "BRL" }
              ]
            }
            """

        val spec = mapper.readValue<MappingSpec>(json)

        assertEquals(
            MappingSpec(
                lookups =
                    mapOf(
                        "codes" to mapOf("A" to 10, "B" to true, "C" to mapOf("label" to "gold")),
                    ),
                mappings =
                    listOf(
                        Mapping(source = "$.code", target = "$.value", lookup = "codes"),
                        Mapping(
                            source = "$.price",
                            target = "$.total",
                            operation = Operation(operator = "MULTIPLY", operandPath = "$.qty"),
                        ),
                        Mapping(
                            target = "$.currency",
                            constant = "BRL",
                        ),
                    ),
            ),
            spec,
        )
    }

    @Test
    fun `leaves out lookups and optional fields when the spec has none`() {
        val spec = mapper.readValue<MappingSpec>("""{ "mappings": [ { "target": "$.b" } ] }""")

        assertEquals(MappingSpec(mappings = listOf(Mapping(target = "$.b"))), spec)
    }

    @Test
    fun `reads an empty spec as one without mappings`() {
        assertEquals(MappingSpec(), mapper.readValue<MappingSpec>("{}"))
    }

    @Test
    fun `writes a spec that reads back the same`() {
        val spec =
            MappingSpec(
                lookups = mapOf("statuses" to mapOf("P" to "PAID", "X" to null)),
                mappings =
                    listOf(
                        Mapping(
                            "$.status",
                            "$.state",
                            "statuses",
                            Operation("CONCAT", operand = "!"),
                        ),
                    ),
            )

        assertEquals(spec, mapper.readValue<MappingSpec>(mapper.writeValueAsString(spec)))
    }

    @Test
    fun `writes a trace with its output and the paths of each mapping`() {
        val traced =
            TracedTransformation(
                output = mapOf("b" to 1),
                trace = listOf(MappingTrace(0, listOf(TracedWrite(listOf("$['a']"), "$['b']")))),
            )

        assertEquals(
            """{"output":{"b":1},"trace":[{"index":0,"writes":[{"sources":["$['a']"],"target":"$['b']","operands":[]}]}],"input":null}""",
            mapper.writeValueAsString(traced),
        )
    }
}
