package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.ProcessorStep
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Built-in processors")
class BuiltInProcessorTest {

    private val transformer = JsonTransformer()

    private fun run(
        input: String,
        mappings: List<Mapping>,
        pre: List<ProcessorStep> = emptyList(),
        post: List<ProcessorStep> = emptyList(),
    ) =
        transformer
            .compile(
                MappingSpec(
                    mappings = mappings,
                    preProcessors = pre,
                    postProcessors = post,
                ),
            )
            .transform(input)

    private fun errors(vararg calls: ProcessorStep) =
        assertThrows<SpecValidationException> {
                transformer.compile(
                    MappingSpec(
                        mappings = listOf(Mapping("$.a", "$.b")),
                        preProcessors = calls.toList(),
                    ),
                )
            }
            .errors
            .map { it.toString() }

    @Test
    fun `UNWRAP makes the value at a path the whole input`() {
        val output =
            run(
                """{"meta": {"page": 1}, "data": {"order": {"id": "A-1"}}}""",
                listOf(Mapping("$.order.id", "$.number")),
                pre = listOf(ProcessorStep("UNWRAP", mapOf("path" to "$.data"))),
            )

        assertEquals(mapOf("number" to "A-1"), output)
    }

    @Test
    fun `UNWRAP can make a list the input`() {
        val output =
            run(
                """{"data": [{"id": 1}, {"id": 2}]}""",
                listOf(Mapping("$[*].id", "$.ids[*]")),
                pre = listOf(ProcessorStep("UNWRAP", mapOf("path" to "$.data"))),
            )

        assertEquals(mapOf("ids" to listOf(1, 2)), output)
    }

    @Test
    fun `UNWRAP fails when the path has nothing to unwrap`() {
        val error =
            assertThrows<TransformationException> {
                run(
                    """{"meta": {}}""",
                    listOf(Mapping("$.id", "$.id")),
                    pre = listOf(ProcessorStep("UNWRAP", mapOf("path" to "$.data"))),
                )
            }

        assertEquals(
            "Processor UNWRAP failed: there is no object or array at '$.data'",
            error.message,
        )
    }

    @Test
    fun `UNWRAP needs one definite JSONPath`() {
        assertEquals(
            listOf(
                "INVALID_PROCESSOR_ARGS: Processor 'UNWRAP' needs a 'path': one JSONPath to a single place.",
                "INVALID_PROCESSOR_ARGS: Processor 'UNWRAP' needs a 'path': one JSONPath to a single place.",
            ),
            errors(
                ProcessorStep("UNWRAP"),
                ProcessorStep("UNWRAP", mapOf("path" to "$.items[*]")),
            ),
        )
    }

    @Test
    fun `REMOVE deletes every field its paths match, wildcards included`() {
        val output =
            run(
                """{"id": 1, "token": "x", "items": [{"sku": "A", "cost": 3}, {"sku": "B", "cost": 4}]}""",
                listOf(Mapping("$", "$.copy")),
                pre =
                    listOf(
                        ProcessorStep(
                            "REMOVE",
                            mapOf("paths" to listOf("$.token", "$.items[*].cost", "$.missing")),
                        ),
                    ),
            )

        assertEquals(
            mapOf(
                "copy" to
                    mapOf("id" to 1, "items" to listOf(mapOf("sku" to "A"), mapOf("sku" to "B"))),
            ),
            output,
        )
    }

    @Test
    fun `REMOVE cleans the output as a post-processor`() {
        val output =
            run(
                """{"id": 1, "cost": 3}""",
                listOf(Mapping("$.id", "$.id"), Mapping("$.cost", "$.internal.cost")),
                post = listOf(ProcessorStep("REMOVE", mapOf("paths" to listOf("$.internal")))),
            )

        assertEquals(mapOf("id" to 1), output)
    }

    @Test
    fun `REMOVE needs a list of valid JSONPaths`() {
        assertEquals(
            listOf(
                "INVALID_PROCESSOR_ARGS: Processor 'REMOVE' needs 'paths': a list of JSONPaths.",
                "INVALID_PROCESSOR_ARGS: Processor 'REMOVE' needs 'paths': a list of JSONPaths.",
            ),
            errors(
                ProcessorStep("REMOVE", mapOf("paths" to "$.a")),
                ProcessorStep("REMOVE", mapOf("paths" to listOf(""))),
            ),
        )
    }

    @Test
    fun `REMOVE refuses the root, which cannot be deleted`() {
        assertEquals(
            listOf(
                "INVALID_PROCESSOR_ARGS: Processor 'REMOVE' cannot remove the whole document '$'.",
            ),
            errors(ProcessorStep("REMOVE", mapOf("paths" to listOf("$.a", "$")))),
        )
    }

    @Test
    fun `REMOVE_NULLS drops null fields at any depth and keeps list positions`() {
        val output =
            run(
                """{"id": 1, "note": null, "lines": [{"sku": "A", "gift": null}, null]}""",
                listOf(Mapping("$", "$.copy")),
                post = listOf(ProcessorStep("REMOVE_NULLS")),
            )

        assertEquals(
            mapOf("copy" to mapOf("id" to 1, "lines" to listOf(mapOf("sku" to "A"), null))),
            output,
        )
    }

    @Test
    fun `refuses an added processor with the name of a built-in one`() {
        val unwrap = Processor.of("UNWRAP") { document, _ -> document }

        val error =
            assertThrows<IllegalArgumentException> {
                JsonTransformer.builder().processor(unwrap).build()
            }

        assertEquals("Processor names must be unique, repeated: [UNWRAP]", error.message)
    }
}
