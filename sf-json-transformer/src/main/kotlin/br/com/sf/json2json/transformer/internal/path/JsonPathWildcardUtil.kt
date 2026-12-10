package br.com.sf.json2json.transformer.internal.path

import com.jayway.jsonpath.JsonPath

/** Tells whether a path walks the elements of a list with `[*]`. */
internal object JsonPathWildcardUtil {

    private const val WILDCARD_PATTERN = "[*]"
    private val FUNCTION_END_REGEX = Regex("\\.\\w+\\(\\)\\s*$")

    /** A spaced wildcard (`[ * ]`), outside or inside quotes alike. */
    private val SPACED_WILDCARD = Regex("""\[\s*\*\s*]""")

    /**
     * [path] without surrounding whitespace and with its wildcards written `[*]`. Whitespace inside
     * a key (`$['first name']`) is part of the key and stays.
     */
    fun tidy(path: String): String = path.trim().replace(SPACED_WILDCARD, WILDCARD_PATTERN)

    /** How many `[*]` wildcards [path] has. */
    fun count(path: String): Int = SPACED_WILDCARD.findAll(path).count()

    /**
     * Whether [path] has a `[*]` wildcard. A path that ends in a function (`$.a[*].n.sum()`) reads
     * one value, so it does not count.
     */
    fun isArrayWildCard(path: String): Boolean {
        val cleanPath = tidy(path)
        if (JsonPath.compile(cleanPath).path.contains(FUNCTION_END_REGEX)) return false
        return cleanPath.contains(WILDCARD_PATTERN)
    }
}
