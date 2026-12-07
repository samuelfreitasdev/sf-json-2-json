package br.com.sf.json2json.transformer.api.components.validation

import com.jayway.jsonpath.JsonPath

/** Utility class for JsonPath operations. */
internal object JsonPathUtil {

    private const val FUNCTION_PATH_PATTERN = "\\(\\)"

    /** Checks if a JsonPath is a function path. */
    fun isFunctionPath(compiledPath: JsonPath): Boolean =
        compiledPath.path.contains(FUNCTION_PATH_PATTERN)
}
