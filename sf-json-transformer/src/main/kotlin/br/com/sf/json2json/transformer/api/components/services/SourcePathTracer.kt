package br.com.sf.json2json.transformer.api.components.services

import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Tells which concrete paths of the input a source path reads, normalized as `$['a'][0]`. */
internal class SourcePathTracer {

    /**
     * The paths [path] matches in [jsonContext]: one for a definite path, one per match for a
     * wildcard, filter or deep scan, and the paths a function reads (`$.sum($.a[*].n)`,
     * `$.a.length()`). Empty for no path (a constant) or no match.
     */
    fun paths(path: String?, jsonContext: DocumentContext): List<String> {
        if (path == null) return emptyList()
        val listed = pathList(jsonContext).read<List<String>?>(path)
        return listed ?: functionArguments(path).flatMap { paths(it, jsonContext) }
    }

    /** The normalized form of a path, e.g. `$.a.b[0]` → `$['a']['b'][0]`. */
    fun normalize(path: String): String = JsonPath.compile(path).path

    private fun pathList(jsonContext: DocumentContext): DocumentContext =
        JsonPath.using(
                jsonContext
                    .configuration()
                    .addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS)
            )
            .parse(jsonContext.json<Any>())

    /**
     * The paths a function reads: `$.sum($.a, $.b)` reads `$.a` and `$.b`, `$.a.length()` reads
     * `$.a`; none for anything else.
     */
    private fun functionArguments(path: String): List<String> {
        ROOT_FUNCTION.matchEntire(path)?.let { match ->
            return splitTopLevel(match.groupValues[1]).filter { it.startsWith("$") }
        }
        TRAILING_FUNCTION.matchEntire(path)?.let { match ->
            return listOf(match.groupValues[1])
        }
        return emptyList()
    }

    /** Splits on commas that are not inside brackets, parentheses or quotes. */
    private fun splitTopLevel(arguments: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        var quote: Char? = null
        for (char in arguments) {
            when {
                quote != null -> if (char == quote) quote = null
                char == '\'' || char == '"' -> quote = char
                char == '[' || char == '(' -> depth++
                char == ']' || char == ')' -> depth--
                char == ',' && depth == 0 -> {
                    parts += current.toString().trim()
                    current.clear()
                    continue
                }
            }
            current.append(char)
        }
        parts += current.toString().trim()
        return parts
    }

    private companion object {
        val ROOT_FUNCTION = Regex("^\\$\\.\\w+\\((.+)\\)\$")
        val TRAILING_FUNCTION = Regex("^(.+)\\.\\w+\\(\\)\$")
    }
}
