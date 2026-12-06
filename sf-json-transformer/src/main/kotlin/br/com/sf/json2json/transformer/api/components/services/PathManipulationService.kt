package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.PathMapping
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Handles path manipulation operations like wildcard expansion. */
class PathManipulationService {

    /**
     * Expands a wildcard mapping into definite mappings, one per element matched in [source].
     *
     * Every `[*]` of the source path is resolved to the concrete index of each match, and those
     * indexes are copied, in order, to the `[*]` of the target path:
     * - same number of wildcards: `$[*].ids[*]` → `$.out[*].codes[*]` maps `$[i].ids[j]` to
     *   `$.out[i].codes[j]`;
     * - fewer wildcards in the target (flattening): the leading target wildcards take the leading
     *   source indexes and the last one is a sequential counter, so `$[*].ids[*]` → `$.all[*]` maps
     *   every id to `$.all[0]`, `$.all[1]`, ...
     *
     * Mappings with a single source wildcard, with more wildcards in the target than in the source,
     * or whose source path cannot be aligned with its matches (e.g. deep scan `..`) are returned
     * unchanged and handled as a whole array by the [TransformationExecutor].
     */
    fun expandArrayPaths(
        srcPath: String,
        dstPath: String,
        source: DocumentContext,
    ): List<PathMapping> {
        val srcPathTrimmed = srcPath.replace(WHITESPACE, "")
        val dstPathTrimmed = dstPath.replace(WHITESPACE, "")
        val unchanged = listOf(PathMapping(source = srcPathTrimmed, target = dstPathTrimmed))

        val srcWildcards = countWildcards(srcPathTrimmed)
        val dstWildcards = countWildcards(dstPathTrimmed)
        if (srcWildcards < 2 || dstWildcards == 0 || dstWildcards > srcWildcards) {
            return unchanged
        }

        val pattern = segments(JsonPath.compile(srcPathTrimmed).path)
        val wildcardPositions = pattern.indices.filter { pattern[it] == WILDCARD }
        if (wildcardPositions.size != srcWildcards) return unchanged

        val matches = mutableListOf<Pair<String, List<Int>>>()
        for (concretePath in concretePaths(srcPathTrimmed, source)) {
            val concrete = segments(concretePath)
            if (concrete.size != pattern.size) return unchanged
            val indexes = wildcardPositions.map { concrete[it].removeSurrounding("[", "]").toInt() }
            matches += concretePath to indexes
        }

        val counters = mutableMapOf<List<Int>, Int>()
        return matches.map { (concretePath, indexes) ->
            val targetIndexes =
                if (dstWildcards == srcWildcards) {
                    indexes
                } else {
                    val prefix = indexes.take(dstWildcards - 1)
                    val position = counters.merge(prefix, 1, Int::plus)!! - 1
                    prefix + position
                }
            PathMapping(
                source = concretePath,
                target = replaceWildcards(dstPathTrimmed, targetIndexes),
            )
        }
    }

    fun replaceWildCardWith(target: String, index: Int): String {
        return target.replace(WILDCARD, "[$index]")
    }

    /** Returns the normalized definite paths (e.g. `$[0]['a'][1]`) matched by [path]. */
    private fun concretePaths(path: String, source: DocumentContext): List<String> {
        val configuration =
            source.configuration().addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS)
        val result = JsonPath.using(configuration).parse(source.json<Any?>()).read<Any?>(path)
        return result?.let { configuration.jsonProvider().toIterable(it).map { it.toString() } }
            ?: emptyList()
    }

    /** Replaces each `[*]` of [path], left to right, with the corresponding entry of [indexes]. */
    private fun replaceWildcards(path: String, indexes: List<Int>): String {
        val result = StringBuilder()
        var from = 0
        for (index in indexes) {
            val at = path.indexOf(WILDCARD, from)
            result.append(path, from, at).append('[').append(index).append(']')
            from = at + WILDCARD.length
        }
        return result.append(path, from, path.length).toString()
    }

    private fun countWildcards(path: String): Int =
        path.windowed(WILDCARD.length).count { it == WILDCARD }

    /** Splits a normalized JsonPath (`$[*]['a']['b'][0]`) into its bracket segments. */
    private fun segments(normalizedPath: String): List<String> =
        SEGMENT.findAll(normalizedPath).map { it.value }.toList()

    private companion object {
        const val WILDCARD = "[*]"
        val WHITESPACE = "\\s".toRegex()
        val SEGMENT = Regex("""\['(?:[^'\\]|\\.)*'\]|\[[^\]]*\]""")
    }
}
