package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.PathMapping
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
import com.jayway.jsonpath.spi.json.JacksonJsonProvider
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider

/** Main transformation provider that orchestrates the transformation process. */
class JsonPathTransformationProvider(
    private val specificationParser: SpecificationParser = SpecificationParser(),
    private val transformationExecutor: TransformationExecutor =
        createDefaultTransformationExecutor(),
    private val pathManipulationService: PathManipulationService = PathManipulationService(),
) : TransformationProvider<JsonPathTransformationSpec> {

    override fun spec(input: String, configuration: Configuration): JsonPathTransformationSpec {
        return specificationParser.parseAndValidate(input, configuration)
    }

    override fun transform(
        source: String,
        spec: JsonPathTransformationSpec,
        configuration: Configuration,
    ): Map<String, Any?> {
        val configuredContext = configureJsonPath(configuration)
        val inputObject = JsonPath.parse("{}", configuredContext)
        val jsonContext = JsonPath.parse(source)
        val model = spec.get()

        return processPathMappings(model, inputObject, jsonContext, configuredContext)
    }

    private fun configureJsonPath(configuration: Configuration): Configuration {
        return configuration
            .addOptions(Option.SUPPRESS_EXCEPTIONS)
            .mappingProvider(JacksonMappingProvider())
            .jsonProvider(JacksonJsonProvider())
    }

    private fun processPathMappings(
        model: TransformationModel,
        inputObject: com.jayway.jsonpath.DocumentContext,
        jsonContext: com.jayway.jsonpath.DocumentContext,
        configuration: Configuration,
    ): Map<String, Any?> {

        val transformed: Map<String, Any?> =
            model.pathMappings
                .map {
                    if (isArrayWildcardMapping(it)) {
                        processArrayWildcardMapping(
                            it,
                            inputObject,
                            jsonContext,
                            configuration,
                            model,
                        )
                    } else {
                        transformationExecutor.executeTransformation(
                            it,
                            inputObject,
                            configuration,
                            jsonContext,
                            model,
                        )
                    }
                }
                .flatMap { it.entries }
                .associate { it.key to it.value }

        return transformed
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
    ): Map<String, Any?> {
        val expandedPaths =
            pathManipulationService.expandArrayPaths(
                pathMapping.source!!,
                pathMapping.target.orEmpty(),
            )

        val transformed: Map<String, Any?> =
            expandedPaths
                .map {
                    it.copy(
                        lookupTable = pathMapping.lookupTable,
                        additionalTransform = pathMapping.additionalTransform,
                    )
                }
                .map { expandedMapping ->
                    transformationExecutor.executeTransformation(
                        expandedMapping,
                        inputObject,
                        configuration,
                        jsonContext,
                        model,
                    )
                }
                .flatMap { it.entries }
                .associate { it.key to it.value }

        return transformed
    }

    companion object {
        private fun createDefaultTransformationExecutor(): TransformationExecutor {
            val sourceValueExtractor = SourceValueExtractor()
            val operatorValidator = OperatorValidator()
            val lookupService = LookupService()
            val pathManipulationService = PathManipulationService()

            return TransformationExecutor(
                sourceValueExtractor,
                operatorValidator,
                lookupService,
                pathManipulationService,
            )
        }
    }
}
