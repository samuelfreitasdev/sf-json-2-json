package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.components.services.CompiledMapping
import br.com.sf.json2json.transformer.api.components.services.SpecRunner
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
) {
    private val runOrder: List<CompiledMapping> = CompiledMapping.inRunOrder(model.pathMappings)

    /**
     * Transforms [input], a JSON object or array: a `Map`, a `List` or JSON text. The input is not
     * changed.
     *
     * @throws br.com.sf.json2json.transformer.api.domain.exception.TransformationException when a
     *   mapping cannot be applied to this input, such as an operator given a value of the wrong
     *   type.
     */
    fun transform(input: Any): Map<String, Any?> =
        runner.run(document(input), model, runOrder, null)

    /**
     * Transforms like [transform], and also returns, for each mapping, the input paths it read and
     * the output paths it wrote.
     */
    fun trace(input: Any): TracedTransformation {
        val trace = mutableListOf<MappingTrace>()
        val output = runner.run(document(input), model, runOrder, trace)
        return TracedTransformation(output, trace)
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
