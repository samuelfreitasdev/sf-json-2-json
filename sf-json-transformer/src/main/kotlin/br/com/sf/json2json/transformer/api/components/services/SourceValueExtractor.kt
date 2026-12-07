package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.validation.ScalarTypeValidator
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.JsonPathException
import com.jayway.jsonpath.PathNotFoundException

/** Handles extraction and processing of source values from JSON documents. */
internal class SourceValueExtractor {

    fun extractSourceValue(
        pathMapping: PathMapping,
        jsonContext: DocumentContext,
        configuration: Configuration,
    ): SourceValueResult {
        val srcPath = pathMapping.source
        val additionalTransform = pathMapping.additionalTransform

        validatePathMapping(pathMapping)

        val constantSourceValue = additionalTransform?.constantSourceValue
        val additionalSourcePath = additionalTransform?.sourcePath
        val operator = additionalTransform?.operator

        validateAdditionalTransform(
            pathMapping,
            additionalTransform,
            constantSourceValue,
            additionalSourcePath,
            operator,
        )

        return when {
            isConstantValueMapping(srcPath, constantSourceValue, operator) -> {
                SourceValueResult(constantSourceValue, true)
            }
            srcPath != null -> {
                extractFromJsonPath(srcPath, jsonContext, configuration)
            }
            else -> SourceValueResult(null, false)
        }
    }

    fun extractAdditionalSourceValue(
        additionalTransform: SourceTransform?,
        jsonContext: DocumentContext,
    ): Any? {
        if (additionalTransform == null) return null

        return when {
            additionalTransform.constantSourceValue != null ->
                additionalTransform.constantSourceValue
            additionalTransform.sourcePath != null -> {
                try {
                    jsonContext.read<Any?>(JsonPath.compile(additionalTransform.sourcePath))
                } catch (_: PathNotFoundException) {
                    null // Ignore missing values in source document
                }
            }
            else -> null
        }
    }

    private fun validatePathMapping(pathMapping: PathMapping) {
        val srcPath = pathMapping.source
        val additionalTransform = pathMapping.additionalTransform
        val target = pathMapping.target

        if (srcPath == null && additionalTransform == null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.NO_SOURCE_VALUE_FOR_MAPPING,
                    target,
                )
            )
        }
    }

    private fun validateAdditionalTransform(
        pathMapping: PathMapping,
        additionalTransform: SourceTransform?,
        constantSourceValue: Any?,
        additionalSourcePath: String?,
        operator: String?,
    ) {
        if (additionalTransform == null) return

        val srcPath = pathMapping.source

        if (constantSourceValue != null && additionalSourcePath != null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.AMBIGUOUS_ADDITIONAL_TRANSFORM,
                    srcPath,
                )
            )
        }

        if (srcPath == null && constantSourceValue != null && operator != null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.INVALID_OPERATOR_NULL_SRC_PATH,
                    operator,
                )
            )
        }

        if (additionalSourcePath != null && operator == null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.MISSING_OPERATOR,
                    srcPath,
                    additionalSourcePath,
                )
            )
        }
    }

    private fun isConstantValueMapping(
        srcPath: String?,
        constantSourceValue: Any?,
        operator: String?,
    ): Boolean {
        return srcPath == null && constantSourceValue != null && operator == null
    }

    private fun extractFromJsonPath(
        srcPath: String,
        jsonContext: DocumentContext,
        configuration: Configuration,
    ): SourceValueResult {
        val compiledSrcPath = JsonPath.compile(srcPath)
        val srcValue = read(srcPath, compiledSrcPath, jsonContext)
        if (srcValue === NOTHING) return SourceValueResult(null, false)
        if (srcValue == null)
            return SourceValueResult(
                null,
                false,
                isExplicitNull = isExplicitNull(compiledSrcPath, jsonContext, configuration),
            )

        return SourceValueResult(
            processArrayValue(srcValue, srcPath, compiledSrcPath, configuration),
            false,
        )
    }

    /**
     * Reads [path], or returns [NOTHING] when there is nothing to read: a missing path, an
     * aggregation (sum, avg, min, max, stddev) with no number to work on, or first()/last() of an
     * empty list. Any other JsonPath failure is the library's [TransformationException].
     */
    private fun read(srcPath: String, path: JsonPath, jsonContext: DocumentContext): Any? =
        try {
            jsonContext.read<Any?>(path)
        } catch (_: PathNotFoundException) {
            NOTHING
        } catch (ex: JsonPathException) {
            if (ex.message == EMPTY_AGGREGATION) NOTHING else throw unreadable(srcPath, ex)
        } catch (_: IndexOutOfBoundsException) {
            NOTHING
        }

    private fun unreadable(srcPath: String, cause: Exception) =
        TransformationException(
            JsonPathTransformerValidationError.getStringFromBundle(
                JsonPathTransformerValidationError.SOURCE_NOT_READABLE,
                srcPath,
                cause.message,
            )
        )

    private fun processArrayValue(
        srcValue: Any?,
        srcPath: String,
        compiledSrcPath: JsonPath,
        configuration: Configuration,
    ): Any? {
        if (ScalarTypeValidator.isScalar(srcValue)) {
            return srcValue
        }

        // Objects are copied as-is (e.g. `accounts[*]` -> `$.accounts[*]`)
        if (configuration.jsonProvider().isMap(srcValue)) {
            return srcValue
        }

        if (!configuration.jsonProvider().isArray(srcValue)) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.SOURCE_NOT_SCALAR,
                    srcPath,
                    srcValue!!.javaClass.name,
                )
            )
        }

        // An empty list read at a definite path is a value like an empty object; from a deep scan
        // or a filter it means nothing matched, and the mapping is skipped.
        val matchedNothing =
            !compiledSrcPath.isDefinite && configuration.jsonProvider().length(srcValue) == 0
        return if (matchedNothing) null else srcValue
    }

    /**
     * Tells an explicit `null` apart from a missing path, which both read as `null` when
     * [com.jayway.jsonpath.Option.SUPPRESS_EXCEPTIONS] is on: re-reads without any option, so a
     * missing path throws [PathNotFoundException].
     */
    private fun isExplicitNull(
        path: JsonPath,
        jsonContext: DocumentContext,
        configuration: Configuration,
    ): Boolean {
        if (!path.isDefinite) return false
        val strict =
            Configuration.builder()
                .jsonProvider(configuration.jsonProvider())
                .mappingProvider(configuration.mappingProvider())
                .build()
        return try {
            path.read<Any?>(jsonContext.json<Any?>(), strict) == null
        } catch (_: PathNotFoundException) {
            false
        }
    }

    data class SourceValueResult(
        val value: Any?,
        val isConstant: Boolean,
        val isExplicitNull: Boolean = false,
    )

    private companion object {
        /** What [read] returns when the path gives no value at all (unlike an explicit `null`). */
        val NOTHING = Any()

        /**
         * JsonPath's message when sum/avg/min/max/stddev find no number to work on, e.g. over an
         * empty list: treated as a source that matches nothing, so the mapping is skipped.
         */
        const val EMPTY_AGGREGATION =
            "Aggregation function attempted to calculate value using empty array"
    }
}
