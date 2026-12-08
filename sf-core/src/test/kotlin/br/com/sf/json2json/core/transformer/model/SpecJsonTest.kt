package br.com.sf.json2json.core.transformer.model

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The spec JSON users write maps to the model and back without losing anything. */
class SpecJsonTest {

    private val mapper = jacksonObjectMapper()

    @Test
    fun `reads every field of a spec`() {
        val json =
            """
            {
              "lookupTables": [
                { "tableName": "codes", "tableData": { "A": 10, "B": true, "C": { "label": "gold" } } }
              ],
              "pathMappings": [
                { "source": "$.code", "target": "$.value", "lookupTable": "codes" },
                {
                  "source": "$.price",
                  "target": "$.total",
                  "additionalTransform": { "operator": "MUL", "sourcePath": "$.qty" }
                },
                { "target": "$.currency", "additionalTransform": { "constantSourceValue": "BRL" } }
              ]
            }
            """

        val spec = mapper.readValue<TransformationModel>(json)

        assertEquals(
            TransformationModel(
                lookupTables =
                    listOf(
                        LookupTable(
                            tableName = "codes",
                            tableData =
                                mapOf("A" to 10, "B" to true, "C" to mapOf("label" to "gold")),
                        ),
                    ),
                pathMappings =
                    listOf(
                        PathMapping(source = "$.code", target = "$.value", lookupTable = "codes"),
                        PathMapping(
                            source = "$.price",
                            target = "$.total",
                            additionalTransform =
                                SourceTransform(operator = "MUL", sourcePath = "$.qty"),
                        ),
                        PathMapping(
                            target = "$.currency",
                            additionalTransform = SourceTransform(constantSourceValue = "BRL"),
                        ),
                    ),
            ),
            spec,
        )
    }

    @Test
    fun `leaves out lookup tables and optional fields when the spec has none`() {
        val spec =
            mapper.readValue<TransformationModel>("""{ "pathMappings": [ { "target": "$.b" } ] }""")

        assertEquals(TransformationModel(pathMappings = listOf(PathMapping(target = "$.b"))), spec)
    }

    @Test
    fun `reads an empty spec as one without mappings`() {
        assertEquals(TransformationModel(), mapper.readValue<TransformationModel>("{}"))
    }

    @Test
    fun `writes a spec that reads back the same`() {
        val spec =
            TransformationModel(
                lookupTables = listOf(LookupTable("statuses", mapOf("P" to "PAID", "X" to null))),
                pathMappings =
                    listOf(
                        PathMapping(
                            "$.status",
                            "$.state",
                            "statuses",
                            SourceTransform("RHS_STRING_CONCAT", constantSourceValue = "!"),
                        ),
                    ),
            )

        assertEquals(spec, mapper.readValue<TransformationModel>(mapper.writeValueAsString(spec)))
    }

    @Test
    fun `writes a trace with its output and the paths of each mapping`() {
        val traced =
            TracedTransformation(
                output = mapOf("b" to 1),
                trace = listOf(MappingTrace(0, listOf(TracedWrite(listOf("$['a']"), "$['b']")))),
            )

        assertEquals(
            """{"output":{"b":1},"trace":[{"index":0,"writes":[{"sources":["$['a']"],"target":"$['b']","operands":[]}]}]}""",
            mapper.writeValueAsString(traced),
        )
    }
}
