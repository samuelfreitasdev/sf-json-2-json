package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TracedWrite
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.components.services.LookupService
import br.com.sf.json2json.transformer.api.components.services.PathManipulationService
import br.com.sf.json2json.transformer.api.components.services.SourceValueExtractor
import br.com.sf.json2json.transformer.api.components.services.SpecificationParser
import br.com.sf.json2json.transformer.api.components.services.TransformationExecutor
import br.com.sf.json2json.transformer.api.components.validation.JsonPathWildcardUtil.isArrayWildCard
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
        val configuredContext = configureJsonPath(configuration)
        val inputObject = JsonPath.parse("{}", configuredContext)
        val jsonContext = JsonPath.parse(source, configuredContext)
        val model = spec.get()

        return processPathMappings(model, inputObject, jsonContext, configuredContext, trace)
    }

    private fun configureJsonPath(configuration: Configuration): Configuration {
        return configuration.addOptions(Option.SUPPRESS_EXCEPTIONS)
    }

    private fun processPathMappings(
        model: TransformationModel,
        inputObject: com.jayway.jsonpath.DocumentContext,
        jsonContext: com.jayway.jsonpath.DocumentContext,
        configuration: Configuration,
        trace: MutableList<MappingTrace>?,
    ): Map<String, Any?> {

        // A constant that fills a list has no source to tell how many elements there are: it runs
        // after the other mappings, over the elements they put in the output.
        val (fills, inOrder) = model.pathMappings.withIndex().partition { isListFill(it.value) }
        val traces = mutableListOf<MappingTrace>()

        val transformed: Map<String, Any?> =
            (inOrder + fills)
                .map { (index, mapping) ->
                    val writes = trace?.let { mutableListOf<TracedWrite>() }
                    val result =
                        if (isListFill(mapping)) {
                            transformationExecutor.fillList(mapping, inputObject, writes)
                        } else if (isArrayWildcardMapping(mapping)) {
                            processArrayWildcardMapping(
                                mapping,
                                inputObject,
                                jsonContext,
                                configuration,
                                model,
                                writes,
                            )
                        } else {
                            transformationExecutor.executeTransformation(
                                mapping,
                                inputObject,
                                configuration,
                                jsonContext,
                                model,
                                writes,
                            )
                        }
                    writes?.let { traces.add(MappingTrace(index, it)) }
                    result
                }
                .flatMap { it.entries }
                .associate { it.key to it.value }

        trace?.addAll(traces.sortedBy { it.index })
        return transformed
    }

    /** A constant with wildcards in its target, such as `$.items[*].currency`. */
    private fun isListFill(pathMapping: PathMapping): Boolean {
        val transform = pathMapping.additionalTransform ?: return false
        return pathMapping.source == null &&
            transform.constantSourceValue != null &&
            transform.operator == null &&
            isArrayWildCard(pathMapping.target, false)
    }

    private fun isArrayWildcardMapping(pathMapping: PathMapping): Boolean {
        val source = pathMapping.source ?: return false
        val target = pathMapping.target.orEmpty()

        val compiledSrcPath = JsonPath.compile(source)
        val compiledDstPath = JsonPath.compile(target)

        return !compiledSrcPath.isDefinite &&
            !compiledDstPath.isDefinite &&
            isArrayWildCard(source, true) &&
            isArrayWildCard(target, false)
    }

    private fun processArrayWildcardMapping(
        pathMapping: PathMapping,
        inputObject: com.jayway.jsonpath.DocumentContext,
        jsonContext: com.jayway.jsonpath.DocumentContext,
        configuration: Configuration,
        model: TransformationModel,
        writes: MutableList<TracedWrite>?,
    ): Map<String, Any?> {
        val transformed: Map<String, Any?> =
            pathManipulationService
                .expandArrayPaths(pathMapping, jsonContext)
                .map { expandedMapping ->
                    transformationExecutor.executeTransformation(
                        expandedMapping,
                        inputObject,
                        configuration,
                        jsonContext,
                        model,
                        writes,
                    )
                }
                .flatMap { it.entries }
                .associate { it.key to it.value }

        return transformed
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
