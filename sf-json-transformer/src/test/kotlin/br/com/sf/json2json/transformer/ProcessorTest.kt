package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.ProcessorCall
import br.com.sf.json2json.core.transformer.model.TransformationModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Pre- and post-processors")
class ProcessorTest {

    /** Replaces the document with the object at the key named in `key`. */
    private val open =
        Processor.of(
            "OPEN",
            check = { args -> if (args["key"] is String) null else "needs the key to open" },
        ) { document, args ->
            (document as Map<*, *>)[args["key"]] ?: emptyMap<String, Any?>()
        }

    /** Adds `"step": <n>` to the document, after the steps already listed. */
    private val stamp =
        Processor.of("STAMP") { document, args ->
            val map = document as Map<*, *>
            map + ("steps" to (map["steps"] as? List<*>).orEmpty() + args["n"])
        }

    private val failing =
        Processor.of("FAILING") { _, _ -> require(false) { "the input has no header" } }

    private val toList = Processor.of("TO_LIST") { document, _ -> listOf(document) }

    private val transformer =
        JsonTransformer.builder()
            .processor(open)
            .processor(stamp)
            .processor(failing)
            .processor(toList)
            .build()

    private val copyId = PathMapping("$.id", "$.number")

    private fun spec(
        pre: List<ProcessorCall> = emptyList(),
        post: List<ProcessorCall> = emptyList(),
        mappings: List<PathMapping> = listOf(copyId),
    ) = TransformationModel(pathMappings = mappings, preProcessors = pre, postProcessors = post)

    @Test
    fun `reads the sources from the input the pre-processors changed`() {
        val spec = spec(pre = listOf(ProcessorCall("OPEN", mapOf("key" to "data"))))

        val output = transformer.compile(spec).transform(mapOf("data" to mapOf("id" to 7)))

        assertEquals(mapOf("number" to 7), output)
    }

    @Test
    fun `runs the pre-processors in their order`() {
        val spec =
            spec(
                pre =
                    listOf(
                        ProcessorCall("OPEN", mapOf("key" to "outer")),
                        ProcessorCall("OPEN", mapOf("key" to "inner")),
                    ),
            )

        val input = mapOf("outer" to mapOf("inner" to mapOf("id" to 7)))

        assertEquals(mapOf("number" to 7), transformer.compile(spec).transform(input))
    }

    @Test
    fun `changes the output with the post-processors, in their order`() {
        val spec =
            spec(
                post =
                    listOf(
                        ProcessorCall("STAMP", mapOf("n" to 1)),
                        ProcessorCall("STAMP", mapOf("n" to 2)),
                    ),
            )

        val output = transformer.compile(spec).transform(mapOf("id" to 7))

        assertEquals(mapOf("number" to 7, "steps" to listOf(1, 2)), output)
    }

    @Test
    fun `reads a spec with processors from JSON text`() {
        val spec =
            """
            {"preProcessors": [{"processor": "OPEN", "args": {"key": "data"}}],
             "pathMappings": [{"source": "$.id", "target": "$.number"}],
             "postProcessors": [{"processor": "STAMP", "args": {"n": 1}}]}
            """

        val output = transformer.compile(spec).transform("""{"data": {"id": 7}}""")

        assertEquals(mapOf("number" to 7, "steps" to listOf(1)), output)
    }

    @Test
    fun `leaves the caller's input unchanged`() {
        val input = mutableMapOf<String, Any?>("id" to 7)
        val spec = spec(pre = listOf(ProcessorCall("STAMP", mapOf("n" to 1))))

        transformer.compile(spec).transform(input)

        assertEquals(mapOf("id" to 7), input)
    }

    @Test
    fun `rejects a processor no one registered, before or after`() {
        val spec =
            spec(pre = listOf(ProcessorCall("TRIM")), post = listOf(ProcessorCall("SORT_KEYS")))

        val error = assertThrows<SpecValidationException> { transformer.compile(spec) }

        assertEquals(
            listOf(
                "UNKNOWN_PROCESSOR: Processor 'TRIM' is not a recognized processor.",
                "UNKNOWN_PROCESSOR: Processor 'SORT_KEYS' is not a recognized processor.",
            ),
            error.errors.map { it.toString() },
        )
    }

    @Test
    fun `rejects the arguments a processor's check refuses, with its reason`() {
        val spec = spec(pre = listOf(ProcessorCall("OPEN")))

        val error = assertThrows<SpecValidationException> { transformer.compile(spec) }

        assertEquals(
            listOf("INVALID_PROCESSOR_ARGS: Processor 'OPEN' needs the key to open."),
            error.errors.map { it.toString() },
        )
    }

    @Test
    fun `reports the errors of the processors after those of the mappings`() {
        val spec =
            spec(pre = listOf(ProcessorCall("TRIM")), mappings = listOf(PathMapping(null, "$.r")))

        val error = assertThrows<SpecValidationException> { transformer.compile(spec) }

        assertEquals(
            listOf(ErrorCode.MISSING_SOURCE, ErrorCode.UNKNOWN_PROCESSOR),
            error.errors.map { it.code },
        )
    }

    @Test
    fun `fails the transformation when a processor rejects its document`() {
        val spec = spec(pre = listOf(ProcessorCall("FAILING")))

        val error =
            assertThrows<TransformationException> {
                transformer.compile(spec).transform(mapOf("id" to 7))
            }

        assertEquals(ErrorCode.PROCESSOR_FAILED, error.code)
        assertEquals("Processor FAILING failed: the input has no header", error.message)
    }

    @Test
    fun `fails when a post-processor returns something other than an object`() {
        val spec = spec(post = listOf(ProcessorCall("TO_LIST")))

        val error =
            assertThrows<TransformationException> {
                transformer.compile(spec).transform(mapOf("id" to 7))
            }

        assertEquals(
            "Processor TO_LIST failed: the output must stay a JSON object, got list",
            error.message,
        )
    }

    @Test
    fun `lets a pre-processor turn the input into a list`() {
        val spec =
            spec(
                pre = listOf(ProcessorCall("TO_LIST")),
                mappings = listOf(PathMapping("$[0].id", "$.number")),
            )

        assertEquals(mapOf("number" to 7), transformer.compile(spec).transform(mapOf("id" to 7)))
    }

    @Test
    fun `traces the input the pre-processors returned, which the input paths point into`() {
        val spec = spec(pre = listOf(ProcessorCall("OPEN", mapOf("key" to "data"))))

        val traced = transformer.compile(spec).trace(mapOf("data" to mapOf("id" to 7)))

        assertEquals(mapOf("id" to 7), traced.input)
        assertEquals(listOf("$['id']"), traced.trace.single().writes.single().sources)
    }

    @Test
    fun `traces no separate input when the spec has no pre-processors`() {
        val traced = transformer.compile(spec()).trace(mapOf("id" to 7))

        assertEquals(null, traced.input)
    }

    @Test
    fun `keeps the traced input as the mappings read it, whatever the post-processors change`() {
        val spec =
            spec(
                pre = listOf(ProcessorCall("OPEN", mapOf("key" to "data"))),
                post = listOf(ProcessorCall("REMOVE", mapOf("paths" to listOf("$.copy.secret")))),
                mappings = listOf(PathMapping("$", "$.copy")),
            )

        val traced =
            transformer.compile(spec).trace(mapOf("data" to mapOf("id" to 7, "secret" to "x")))

        assertEquals(mapOf("id" to 7, "secret" to "x"), traced.input)
        assertEquals(mapOf("copy" to mapOf("id" to 7)), traced.output)
    }

    @Test
    fun `refuses two processors with the same name`() {
        val builder = JsonTransformer.builder().processor(open).processor(open)

        val error = assertThrows<IllegalArgumentException> { builder.build() }

        assertEquals("Processor names must be unique, repeated: [OPEN]", error.message)
    }
}
