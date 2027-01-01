package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.TransformationException
import br.com.sf.json2json.transformer.internal.validation.ScalarTypeValidator
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.JsonPathException
import com.jayway.jsonpath.PathNotFoundException

/** Handles extraction and processing of source values from JSON documents. */
internal class SourceValueExtractor {

    fun extractSourceValue(
        mapping: Mapping,
        jsonContext: DocumentContext,
        configuration: Configuration,
        compiled: JsonPath? = null,
        path: String? = mapping.source,
    ): SourceValueResult {
        // The spec validation already checked that a mapping without a source has a constant.
        val srcPath = path ?: return SourceValueResult(mapping.constant, true)
        return extractFromJsonPath(
            srcPath,
            compiled ?: JsonPath.compile(srcPath),
            jsonContext,
            configuration,
        )
    }

    /**
     * The source of one element of a wildcard mapping, from its [value], already read at the
     * definite [path]; null when the value is `null`, so the element is read on its own to tell an
     * explicit `null` from a missing value.
     */
    fun element(value: Any?, path: String, configuration: Configuration): SourceValueResult? =
        value?.let {
            SourceValueResult(processArrayValue(it, path, true, configuration), false)
        }

    /** The operand of [operation]: its constant, or the value at its path (`null` if missing). */
    fun extractOperand(operation: Operation, jsonContext: DocumentContext): Any? {
        val path = operation.operandPath ?: return operation.operand
        return readOperand(path, jsonContext)
    }

    /** The value at the operand [path], `null` if missing. */
    fun readOperand(path: String, jsonContext: DocumentContext): Any? =
        try {
            jsonContext.read<Any?>(JsonPath.compile(path))
        } catch (_: PathNotFoundException) {
            null
        }

    private fun extractFromJsonPath(
        srcPath: String,
        compiledSrcPath: JsonPath,
        jsonContext: DocumentContext,
        configuration: Configuration,
    ): SourceValueResult {
        val srcValue = read(srcPath, compiledSrcPath, jsonContext)
        if (srcValue === NOTHING) return SourceValueResult(null, false)
        if (srcValue == null)
            return SourceValueResult(
                null,
                false,
                isExplicitNull = isExplicitNull(compiledSrcPath, jsonContext, configuration),
            )

        return SourceValueResult(
            processArrayValue(srcValue, srcPath, compiledSrcPath.isDefinite, configuration),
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
        ErrorCode.SOURCE_NOT_READABLE.failure(srcPath, cause.message)

    private fun processArrayValue(
        srcValue: Any?,
        srcPath: String,
        definite: Boolean,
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
            throw ErrorCode.SOURCE_NOT_SCALAR.failure(srcPath, srcValue!!.javaClass.name)
        }

        // An empty list read at a definite path is a value like an empty object; from a deep scan
        // or a filter it means nothing matched, and the mapping is skipped.
        val matchedNothing = !definite && configuration.jsonProvider().length(srcValue) == 0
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

    companion object {
        /** The source of an element already known to be an explicit `null`. */
        val EXPLICIT_NULL = SourceValueResult(null, false, isExplicitNull = true)

        /** What [read] returns when the path gives no value at all (unlike an explicit `null`). */
        private val NOTHING = Any()

        /**
         * JsonPath's message when sum/avg/min/max/stddev find no number to work on, e.g. over an
         * empty list: treated as a source that matches nothing, so the mapping is skipped.
         */
        private const val EMPTY_AGGREGATION =
            "Aggregation function attempted to calculate value using empty array"
    }
}
