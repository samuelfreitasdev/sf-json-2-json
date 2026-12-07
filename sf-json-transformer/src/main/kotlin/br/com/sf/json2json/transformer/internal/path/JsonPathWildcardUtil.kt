package br.com.sf.json2json.transformer.internal.path

import com.jayway.jsonpath.JsonPath

/** Tells whether a path walks the elements of a list with `[*]`. */
internal object JsonPathWildcardUtil {

    private const val WILDCARD_PATTERN = "[*]"
    private val FUNCTION_END_REGEX = Regex("\\.\\w+\\(\\)\\s*$")

    /**
     * Whether [path] has a `[*]` wildcard. A path that ends in a function (`$.a[*].n.sum()`) reads
     * one value, so it does not count.
     */
    fun isArrayWildCard(path: String): Boolean {
        val cleanPath = path.replace("\\s".toRegex(), "")
        if (JsonPath.compile(cleanPath).path.contains(FUNCTION_END_REGEX)) return false
        return cleanPath.contains(WILDCARD_PATTERN)
    }
}
