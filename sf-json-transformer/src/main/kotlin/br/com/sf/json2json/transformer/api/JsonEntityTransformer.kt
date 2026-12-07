package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.TransformationModel
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.databind.ObjectMapper
import com.jayway.jsonpath.Configuration
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.measureTimedValue

class JsonEntityTransformer(
    private val mapper: ObjectMapper = DefaultJsonPathConfiguration.objectMapperDefault(),
    private val transformationProvider: JsonPathTransformationProvider =
        JsonPathTransformationProvider(),
    private val configuration: Configuration = defaultConfiguration,
) : EntityTransformerApi {

    private val logger = KotlinLogging.logger {}

    // The default mapper omits nulls, but an explicit null in the input is data to transform.
    private val inputMapper =
        mapper
            .copy()
            .setDefaultPropertyInclusion(
                JsonInclude.Value.construct(JsonInclude.Include.ALWAYS, JsonInclude.Include.ALWAYS)
            )

    /**
     * Transforms [input] (a `Map` or a `List`) according to [spec].
     *
     * Errors are the library's own: `TransformationSpecValidationException` for an invalid spec,
     * `TransformationException` when a mapping cannot be applied to this input.
     */
    override fun transform(input: Any, spec: TransformationModel): Map<String, Any?> {
        require(input is Map<*, *> || input is List<*>) {
            "Input must be a JSON object or array, got ${input::class.simpleName}"
        }

        val (output, duration) =
            measureTimedValue {
                val specMapping = parse(spec)
                transformationProvider.transform(
                    inputMapper.writeValueAsString(input),
                    specMapping,
                    configuration,
                )
            }

        logger.debug {
            "Transformed ${spec.pathMappings.size} mappings in ${duration.inWholeMilliseconds} ms"
        }
        return output
    }

    /** Throws `TransformationSpecValidationException` when [spec] is invalid. */
    override fun validate(spec: TransformationModel) {
        parse(spec)
    }

    private fun parse(spec: TransformationModel) =
        transformationProvider.spec(mapper.writeValueAsString(spec), configuration)

    companion object {

        val defaultConfiguration: Configuration =
            DefaultJsonPathConfiguration.configurationDefault()
    }
}
