package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.ProcessorCall
import br.com.sf.json2json.core.transformer.model.TransformationModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Built-in processors")
class BuiltInProcessorTest {

    private val transformer = JsonTransformer()

    private fun run(
        input: String,
        mappings: List<PathMapping>,
        pre: List<ProcessorCall> = emptyList(),
        post: List<ProcessorCall> = emptyList(),
    ) =
        transformer
            .compile(
                TransformationModel(
                    pathMappings = mappings,
                    preProcessors = pre,
                    postProcessors = post,
                ),
            )
            .transform(input)

    private fun errors(vararg calls: ProcessorCall) =
        assertThrows<SpecValidationException> {
                transformer.compile(
                    TransformationModel(
                        pathMappings = listOf(PathMapping("$.a", "$.b")),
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
                listOf(PathMapping("$.order.id", "$.number")),
                pre = listOf(ProcessorCall("UNWRAP", mapOf("path" to "$.data"))),
            )

        assertEquals(mapOf("number" to "A-1"), output)
    }

    @Test
    fun `UNWRAP can make a list the input`() {
        val output =
            run(
                """{"data": [{"id": 1}, {"id": 2}]}""",
                listOf(PathMapping("$[*].id", "$.ids[*]")),
                pre = listOf(ProcessorCall("UNWRAP", mapOf("path" to "$.data"))),
            )

        assertEquals(mapOf("ids" to listOf(1, 2)), output)
    }

    @Test
    fun `UNWRAP fails when the path has nothing to unwrap`() {
        val error =
            assertThrows<TransformationException> {
                run(
                    """{"meta": {}}""",
                    listOf(PathMapping("$.id", "$.id")),
                    pre = listOf(ProcessorCall("UNWRAP", mapOf("path" to "$.data"))),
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
                ProcessorCall("UNWRAP"),
                ProcessorCall("UNWRAP", mapOf("path" to "$.items[*]")),
            ),
        )
    }

    @Test
    fun `REMOVE deletes every field its paths match, wildcards included`() {
        val output =
            run(
                """{"id": 1, "token": "x", "items": [{"sku": "A", "cost": 3}, {"sku": "B", "cost": 4}]}""",
                listOf(PathMapping("$", "$.copy")),
                pre =
                    listOf(
                        ProcessorCall(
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
                listOf(PathMapping("$.id", "$.id"), PathMapping("$.cost", "$.internal.cost")),
                post = listOf(ProcessorCall("REMOVE", mapOf("paths" to listOf("$.internal")))),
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
                ProcessorCall("REMOVE", mapOf("paths" to "$.a")),
                ProcessorCall("REMOVE", mapOf("paths" to listOf(""))),
            ),
        )
    }

    @Test
    fun `REMOVE_NULLS drops null fields at any depth and keeps list positions`() {
        val output =
            run(
                """{"id": 1, "note": null, "lines": [{"sku": "A", "gift": null}, null]}""",
                listOf(PathMapping("$", "$.copy")),
                post = listOf(ProcessorCall("REMOVE_NULLS")),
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
