package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TransformationModel
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.databind.ObjectMapper
import com.jayway.jsonpath.Configuration
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.measureTimedValue

/**
 * The library's entry point for values already in memory: takes a `Map` or a `List` and a
 * [TransformationModel], and returns the transformed object as a `Map`.
 *
 * @param mapper serializes the input and the spec; see
 *   [DefaultJsonPathConfiguration.objectMapperDefault].
 * @param transformationProvider runs the spec; pass one built with a [NullValuePolicy] to change
 *   how explicit `null`s are handled.
 * @param configuration the JsonPath configuration used to read the input.
 */
class JsonEntityTransformer
@JvmOverloads
constructor(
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
    override fun transform(input: Any, spec: TransformationModel): Map<String, Any?> =
        timed(spec) {
            transformationProvider.transform(serialize(input), parse(spec), configuration)
        }

    /** Same errors as [transform]. */
    override fun trace(input: Any, spec: TransformationModel): TracedTransformation =
        timed(spec) {
            transformationProvider.transformWithTrace(serialize(input), parse(spec), configuration)
        }

    private fun serialize(input: Any): String {
        require(input is Map<*, *> || input is List<*>) {
            "Input must be a JSON object or array, got ${input::class.simpleName}"
        }
        return inputMapper.writeValueAsString(input)
    }

    private fun <T> timed(spec: TransformationModel, block: () -> T): T {
        val (result, duration) = measureTimedValue(block)
        logger.debug {
            "Transformed ${spec.pathMappings.size} mappings in ${duration.inWholeMilliseconds} ms"
        }
        return result
    }

    /** Throws `TransformationSpecValidationException` when [spec] is invalid. */
    override fun validate(spec: TransformationModel) {
        parse(spec)
    }

    private fun parse(spec: TransformationModel) =
        transformationProvider.spec(mapper.writeValueAsString(spec), configuration)

    /** Defaults shared by every instance. */
    companion object {

        /**
         * The JsonPath configuration used when none is given:
         * [DefaultJsonPathConfiguration.configurationDefault].
         */
        val defaultConfiguration: Configuration =
            DefaultJsonPathConfiguration.configurationDefault()
    }
}
