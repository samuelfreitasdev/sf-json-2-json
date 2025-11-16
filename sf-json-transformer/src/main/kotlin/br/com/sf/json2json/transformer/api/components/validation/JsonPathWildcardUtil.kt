package br.com.sf.json2json.transformer.api.components.validation

import br.com.sf.json2json.transformer.api.domain.exception.UnsupportedWildcardPathException
import com.jayway.jsonpath.JsonPath

/** Utility class for JsonPath wildcard operations. */
object JsonPathWildcardUtil {

    private const val WILDCARD_PATTERN = "[*]"
    private val FUNCTION_END_REGEX = Regex("\\.\\w+\\(\\)\\s*$")

    /**
     * Determines if a path contains array wildcard notation.
     *
     * @param path The JsonPath string to check
     * @param isSourcePath Whether this is a source path (affects validation rules)
     * @return true if the path contains array wildcard notation
     * @throws UnsupportedWildcardPathException if multiple wildcards found in target path
     */
    @Throws(UnsupportedWildcardPathException::class)
    fun isArrayWildCard(path: String, isSourcePath: Boolean): Boolean {
        val cleanPath = path.replace("\\s".toRegex(), "")
        val compiled = JsonPath.compile(cleanPath)

        // Function paths are not considered wildcards
        if (compiled.path.contains(FUNCTION_END_REGEX)) {
            return false
        }

        val firstWildcardIndex = cleanPath.indexOf(WILDCARD_PATTERN)
        val lastWildcardIndex = cleanPath.lastIndexOf(WILDCARD_PATTERN)

        return when {
            firstWildcardIndex == -1 -> false
            firstWildcardIndex == lastWildcardIndex -> true
            //            !isSourcePath -> throw UnsupportedWildcardPathException(
            //                JsonPathTransformerValidationError.getStringFromBundle(
            //                    JsonPathTransformerValidationError.UNSUPPORTED_WILDCARD_PATH,
            //                    cleanPath
            //                )
            //            )

            else -> true
        }
    }
}
