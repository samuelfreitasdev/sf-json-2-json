package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TracedWrite
import br.com.sf.json2json.transformer.api.components.services.CompiledMapping.Kind
import br.com.sf.json2json.transformer.api.components.services.LookupService
import br.com.sf.json2json.transformer.api.components.services.PathManipulationService
import br.com.sf.json2json.transformer.api.components.services.SourceValueExtractor
import br.com.sf.json2json.transformer.api.components.services.SpecificationParser
import br.com.sf.json2json.transformer.api.components.services.TransformationExecutor
import br.com.sf.json2json.transformer.api.components.validation.OperatorValidator
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/**
 * Transforms JSON text with a spec: [spec] parses and validates it, [transform] applies it.
 *
 * Use it when the input and the spec are JSON strings; [JsonEntityTransformer] wraps it for values
 * already in memory. Mappings run in order, each writing into the same output.
 *
 * @param nullValuePolicy what to do with a source that is an explicit `null` in the input.
 */
class JsonPathTransformationProvider
internal constructor(
    private val specificationParser: SpecificationParser,
    private val transformationExecutor: TransformationExecutor,
    private val pathManipulationService: PathManipulationService,
) : TransformationProvider<JsonPathTransformationSpec> {

    @JvmOverloads
    constructor(
        nullValuePolicy: NullValuePolicy = NullValuePolicy.WRITE
    ) : this(
        SpecificationParser(),
        createDefaultTransformationExecutor(nullValuePolicy),
        PathManipulationService(),
    )

    /**
     * Parses [input], a spec as JSON, and validates it.
     *
     * @throws
     *   br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
     *   when [input] is not a spec or the spec is invalid; the message lists every error.
     */
    override fun spec(input: String, configuration: Configuration): JsonPathTransformationSpec {
        return specificationParser.parseAndValidate(input, configuration)
    }

    /**
     * Applies [spec] to [source], a JSON object or array as text.
     *
     * @throws br.com.sf.json2json.transformer.api.domain.exception.TransformationException when a
     *   mapping cannot be applied to this input, such as an operator given a value of the wrong
     *   type.
     */
    override fun transform(
        source: String,
        spec: JsonPathTransformationSpec,
        configuration: Configuration,
    ): Map<String, Any?> = run(source, spec, configuration, trace = null)

    /**
     * Transforms like [transform], and also returns, for each mapping, the input paths it read and
     * the output paths it wrote.
     */
    fun transformWithTrace(
        source: String,
        spec: JsonPathTransformationSpec,
        configuration: Configuration,
    ): TracedTransformation {
        val trace = mutableListOf<MappingTrace>()
        val output = run(source, spec, configuration, trace)
        return TracedTransformation(output, trace)
    }

    private fun run(
        source: String,
        spec: JsonPathTransformationSpec,
        configuration: Configuration,
        trace: MutableList<MappingTrace>?,
    ): Map<String, Any?> {
        val configured = configuration.addOptions(Option.SUPPRESS_EXCEPTIONS)
        val output = JsonPath.parse("{}", configured)
        val input = JsonPath.parse(source, configured)
        val model = spec.get()

        // Every mapping writes into the same output document.
        val traces =
            spec.runOrder.map { compiled ->
                val writes = trace?.let { mutableListOf<TracedWrite>() }
                val mapping = compiled.mapping
                when (compiled.kind) {
                    Kind.LIST_FILL -> transformationExecutor.fillList(mapping, output, writes)
                    Kind.WILDCARD_EXPANSION ->
                        pathManipulationService.expandArrayPaths(mapping, input).forEach {
                            transformationExecutor.executeTransformation(
                                it,
                                output,
                                configured,
                                input,
                                model,
                                writes,
                            )
                        }
                    Kind.SINGLE ->
                        transformationExecutor.executeTransformation(
                            mapping,
                            output,
                            configured,
                            input,
                            model,
                            writes,
                        )
                }
                MappingTrace(compiled.index, writes.orEmpty())
            }

        trace?.addAll(traces.sortedBy { it.index })
        return output.json()
    }

    private companion object {
        private fun createDefaultTransformationExecutor(
            nullValuePolicy: NullValuePolicy
        ): TransformationExecutor {
            val sourceValueExtractor = SourceValueExtractor()
            val operatorValidator = OperatorValidator()
            val lookupService = LookupService()
            val pathManipulationService = PathManipulationService()

            return TransformationExecutor(
                sourceValueExtractor,
                operatorValidator,
                lookupService,
                pathManipulationService,
                nullValuePolicy,
            )
        }
    }
}
