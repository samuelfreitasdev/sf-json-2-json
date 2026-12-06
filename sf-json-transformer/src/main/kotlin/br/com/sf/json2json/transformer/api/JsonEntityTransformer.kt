package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.TransformationModel
import com.fasterxml.jackson.databind.ObjectMapper
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.Option
import com.jayway.jsonpath.spi.json.JacksonJsonProvider
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.measureTimedValue

class JsonEntityTransformer(
    private val mapper: ObjectMapper = ObjectMapper(),
    private val transformationProvider: JsonPathTransformationProvider =
        JsonPathTransformationProvider(),
    private val configuration: Configuration = defaultConfiguration,
) : EntityTransformerApi {

    private val logger = KotlinLogging.logger {}

    /**
     * Transforms the input map according to the provided specification using JsonPath.
     *
     * @param input The input map to be transformed.
     * @param spec The transformation specification.
     * @return The transformed map.
     */
    override fun transform(input: Map<String, Any?>, spec: TransformationModel): Map<String, Any?> {

        logger.info { "Starting entity transformation process" }
        logger.debug {
            "Input data structure: keys=[${input.keys.joinToString()}], size=${input.size}"
        }

        return try {
            // Validate input data before transformation
            if (input.isEmpty()) {
                logger.warn { "Received empty input map for transformation" }
                throw IllegalArgumentException("Input data cannot be empty")
            }

            // Log input data characteristics for debugging
            val inputSize = input.size
            val hasNestedObjects = input.values.any { it is Map<*, *> || it is Collection<*> }
            logger.debug { "Input analysis: size=$inputSize, hasNestedObjects=$hasNestedObjects" }

            // Perform the actual transformation
            logger.debug { "Delegating transformation to EntityTransformerApi implementation" }

            val measure = measureTimedValue { transformExecutor(input, spec) }

            val transformedData = measure.value

            logger.debug {
                "Transformation completed in ${measure.duration.inWholeMilliseconds} ms"
            }

            // Validate and log transformation results
            if (transformedData.isEmpty()) {
                logger.warn { "Transformation resulted in empty output data" }
            }

            val outputSize = transformedData.size
            val outputKeys = transformedData.keys.joinToString()
            logger.debug { "Output data structure: keys=[$outputKeys], size=$outputSize" }

            logger.info {
                "Entity transformation completed successfully - " +
                    "input_size=$inputSize, output_size=$outputSize, execution_time=${measure.duration.inWholeMilliseconds} ms"
            }

            transformedData
        } catch (e: IllegalArgumentException) {
            logger.error(e) { "Invalid input data provided for transformation: ${e.message}" }
            throw e
        } catch (e: UnsupportedOperationException) {
            logger.error(e) { "Unsupported transformation operation requested: ${e.message}" }
            throw e
        } catch (e: Exception) {
            logger.error(e) { "Unexpected error during entity transformation: ${e.message}" }
            throw RuntimeException("Entity transformation failed due to unexpected error", e)
        }
    }

    private fun transformExecutor(
        input: Map<String, Any?>,
        spec: TransformationModel,
    ): Map<String, Any?> {
        // Load transformation specification
        val specJson = mapper.writeValueAsString(spec)
        val specMapping = transformationProvider.spec(specJson, configuration)

        val sourceJson = json(input)

        // Transform document
        val transformed = transformationProvider.transform(sourceJson, specMapping, configuration)

        return transformed
    }

    private fun json(map: Map<String, Any?>) = mapper.writeValueAsString(map)

    companion object {

        val defaultConfiguration: Configuration =
            Configuration.builder()
                .options(Option.SUPPRESS_EXCEPTIONS)
                .jsonProvider(JacksonJsonProvider())
                .mappingProvider(JacksonMappingProvider())
                .build()
    }
}
