package br.com.sf.json2json.transformer

/**
 * A step a spec can name in its `preProcessors` or `postProcessors`: it gets the whole document (an
 * object or a list, already parsed) and the step's `args`, and returns the document to pass on.
 * Pre-processors change the input before the mappings read it; post-processors change the output
 * after the mappings write it.
 *
 * [check] looks at a step's `args` when the spec is compiled, and returns why they are refused, or
 * `null` when they are fine; a refusal is an `INVALID_PROCESSOR_ARGS` error of the spec. A process
 * that rejects its document with `require(...)` (an `IllegalArgumentException`) fails the
 * transformation with `PROCESSOR_FAILED` and that message.
 *
 * ```kotlin
 * val unwrap = Processor.of("UNWRAP") { document, args -> (document as Map<*, *>)[args["key"]] }
 * val transformer = JsonTransformer.builder().processor(unwrap).build()
 * ```
 */
class Processor
private constructor(
    val name: String,
    private val check: (args: Map<String, Any?>) -> String?,
    private val process: (document: Any, args: Map<String, Any?>) -> Any?,
) {

    /** Why [args] are refused, or `null` when this processor accepts them. */
    internal fun refusal(args: Map<String, Any?>): String? = check(args)

    /**
     * Runs the process on [document]. The result must be an object or a list, and an object when
     * [objectOnly] (the output of a transformation is an object).
     */
    internal fun apply(document: Any, args: Map<String, Any?>, objectOnly: Boolean): Any {
        val result =
            try {
                process(document, args)
            } catch (ex: IllegalArgumentException) {
                throw ErrorCode.PROCESSOR_FAILED.failure(name, ex.message, cause = ex)
            }
        val expected = if (objectOnly) "a JSON object" else "a JSON object or array"
        if (result is Map<*, *> || (!objectOnly && result is List<*>)) return result
        val found = ValueType.labelOf(result)
        throw ErrorCode.PROCESSOR_FAILED.failure(name, "the output must stay $expected, got $found")
    }

    companion object {
        /** A processor that accepts any `args`. */
        @JvmStatic
        fun of(name: String, process: (document: Any, args: Map<String, Any?>) -> Any?) =
            Processor(name, { null }, process)

        /** A processor whose `args` are checked by [check] when the spec is compiled. */
        @JvmStatic
        fun of(
            name: String,
            check: (args: Map<String, Any?>) -> String?,
            process: (document: Any, args: Map<String, Any?>) -> Any?,
        ) = Processor(name, check, process)
    }
}
