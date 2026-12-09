package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.internal.processor.ProcessorRegistry
import br.com.sf.json2json.transformer.internal.run.CompiledMapping
import br.com.sf.json2json.transformer.internal.run.SpecRunner
import com.jayway.jsonpath.Configuration

/**
 * A spec that passed validation, ready to run on any number of inputs: made by
 * [JsonTransformer.compile]. How each mapping runs is decided once, here. Thread-safe.
 *
 * @property model the spec this was compiled from.
 */
class CompiledSpec
internal constructor(
    val model: TransformationModel,
    private val runner: SpecRunner,
    private val configuration: Configuration,
    processors: ProcessorRegistry,
) {
    private val runOrder: List<CompiledMapping> = CompiledMapping.inRunOrder(model.pathMappings)
    private val pre = processors.chain(model.preProcessors, objectOnly = false)
    private val post = processors.chain(model.postProcessors, objectOnly = true)

    /**
     * Transforms [input], a JSON object or array: a `Map`, a `List` or JSON text. The input is not
     * changed.
     *
     * The pre-processors run first, then the mappings, then the post-processors.
     *
     * @throws TransformationException when a mapping cannot be applied to this input, such as an
     *   operator given a value of the wrong type, or a processor fails.
     */
    fun transform(input: Any): Map<String, Any?> = run(pre.run(document(input)), null)

    /**
     * Transforms like [transform], and also returns, for each mapping, the input paths it read and
     * the output paths it wrote. The input paths are in the input the pre-processors returned, and
     * the output paths in the output before the post-processors.
     */
    fun trace(input: Any): TracedTransformation {
        val trace = mutableListOf<MappingTrace>()
        val processed = pre.run(document(input))
        // Copied before the run: an output value may be the same object, and a post-processor
        // may change it.
        val read = if (model.preProcessors.isEmpty()) null else copy(processed)
        return TracedTransformation(run(processed, trace), trace, read)
    }

    /** Runs the mappings and the post-processors on [document], already pre-processed. */
    private fun run(document: Any, trace: MutableList<MappingTrace>?): Map<String, Any?> {
        val output = runner.run(document, model, runOrder, trace)
        @Suppress("UNCHECKED_CAST")
        return post.run(output) as Map<String, Any?>
    }

    /**
     * The input as a document the run can read: text is parsed, and a `Map` or `List` is copied, so
     * values the output takes from the input never share state with the caller's objects.
     */
    private fun document(input: Any): Any {
        val document =
            if (input is String)
                runCatching { configuration.jsonProvider().parse(input) }
                    .getOrElse { throw IllegalArgumentException("Input is not valid JSON", it) }
            else copy(input)
        require(document is Map<*, *> || document is List<*>) {
            "Input must be a JSON object or array, got ${input::class.simpleName}"
        }
        return document
    }

    private fun copy(value: Any?): Any? =
        when (value) {
            is Map<*, *> ->
                value.entries.associateTo(LinkedHashMap()) { it.key.toString() to copy(it.value) }
            is List<*> -> value.mapTo(ArrayList(value.size)) { copy(it) }
            else -> value
        }
}
