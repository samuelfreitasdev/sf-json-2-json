package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.internal.run.TransformationExecutor
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Handles path manipulation operations like wildcard expansion. */
internal class PathManipulationService {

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
     * Mappings with more wildcards in the target than in the source, or whose source path cannot be
     * aligned with its matches (e.g. deep scan `..`), are returned unchanged and handled as a whole
     * array by the [TransformationExecutor].
     */
    fun expandArrayPaths(
        srcPath: String,
        dstPath: String,
        source: DocumentContext,
    ): List<PathMapping> = expandArrayPaths(PathMapping(source = srcPath, target = dstPath), source)

    /**
     * Expands [mapping] like [expandArrayPaths] and carries its lookup table and additional
     * transform to every expanded mapping. The `[*]` of an operand path (`additionalTransform.
     * sourcePath`) take the leading source indexes, so `$[*].items[*].price` times
     * `$[*].items[*].qty` multiplies the fields of the same item, and `$[*].rate` reads the rate of
     * the item's parent.
     */
    fun expandArrayPaths(mapping: PathMapping, source: DocumentContext): List<PathMapping> {
        val srcPath = mapping.source ?: return listOf(mapping)
        val dstPath = mapping.target
        val srcPathTrimmed = srcPath.replace(WHITESPACE, "")
        val dstPathTrimmed = dstPath.replace(WHITESPACE, "")
        val unchanged = listOf(mapping.copy(source = srcPathTrimmed, target = dstPathTrimmed))

        val srcWildcards = countWildcards(srcPathTrimmed)
        val dstWildcards = countWildcards(dstPathTrimmed)
        if (srcWildcards == 0 || dstWildcards == 0 || dstWildcards > srcWildcards) {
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
            mapping.copy(
                source = concretePath,
                target = replaceWildcards(dstPathTrimmed, targetIndexes),
                additionalTransform = mapping.additionalTransform?.withOperandAt(indexes),
            )
        }
    }

    private fun SourceTransform.withOperandAt(indexes: List<Int>): SourceTransform {
        val operand = sourcePath ?: return this
        val wildcards = countWildcards(operand)
        if (wildcards == 0 || wildcards > indexes.size) return this
        return copy(sourcePath = replaceWildcards(operand, indexes.take(wildcards)))
    }

    /**
     * The definite paths [target] points to in [document], one per list element it matches:
     * `$.items[*].lines[*].unit` gives `$['items'][0]['lines'][1]['unit']` for every line of every
     * item that exists. The path up to its last list segment, a wildcard or a fixed index, must
     * already exist, so `$.items[*].lines[3].unit` only writes in the items that have a 4th line.
     * Empty when no such element exists.
     */
    fun elementPaths(target: String, document: DocumentContext): List<String> {
        val segments = segments(JsonPath.compile(target).path)
        val lastListSegment = segments.indexOfLast { it == WILDCARD || INDEX.matches(it) }
        val elements = "$" + segments.take(lastListSegment + 1).joinToString("")
        val rest = segments.drop(lastListSegment + 1).joinToString("")
        return concretePaths(elements, document).map { it + rest }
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
        val INDEX = Regex("""\[\d+]""")
        val SEGMENT = Regex("""\['(?:[^'\\]|\\.)*'\]|\[[^\]]*\]""")
    }
}
