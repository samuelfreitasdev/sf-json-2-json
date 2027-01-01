package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.transformer.internal.run.SourceValueExtractor
import br.com.sf.json2json.transformer.internal.run.TransformationExecutor
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.EvaluationListener
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Handles path manipulation operations like wildcard expansion. */
internal class PathManipulationService(private val directReading: Boolean = false) {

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
    ): List<Mapping> =
        expand(Mapping(source = srcPath, target = dstPath), source).map { it.mapping }

    /**
     * Expands [mapping] like [expandArrayPaths] and carries its lookup and operation to every
     * expanded mapping. The `[*]` of an operand path (`operation.operandPath`) take the leading
     * source indexes, so `$[*].items[*].price` times `$[*].items[*].qty` multiplies the fields of
     * the same item, and `$[*].rate` reads the rate of the item's parent.
     *
     * Each element comes with its source value, read with all the others in one pass, and its
     * target split into segments, so neither path is compiled again for each element.
     */
    fun expand(mapping: Mapping, source: DocumentContext): List<PreparedMapping> {
        val srcPath = mapping.source ?: return listOf(PreparedMapping(mapping))
        val dstPath = mapping.target
        val srcPathTrimmed = JsonPathWildcardUtil.tidy(srcPath)
        val dstPathTrimmed = JsonPathWildcardUtil.tidy(dstPath)
        val unchanged =
            listOf(PreparedMapping(mapping.copy(source = srcPathTrimmed, target = dstPathTrimmed)))

        val srcWildcards = countWildcards(srcPathTrimmed)
        val dstWildcards = countWildcards(dstPathTrimmed)
        if (srcWildcards == 0 || dstWildcards == 0 || dstWildcards > srcWildcards) {
            return unchanged
        }

        val pattern = segments(JsonPath.compile(srcPathTrimmed).path)
        val wildcardPositions = pattern.indices.filter { pattern[it] == WILDCARD }
        if (wildcardPositions.size != srcWildcards) return unchanged

        // Only with this option does a missing leaf match, with the same null as one in the input.
        val nullsAreExplicit = Option.DEFAULT_PATH_LEAF_TO_NULL !in source.configuration().options
        val direct =
            if (directReading && nullsAreExplicit) readDirectly(srcPathTrimmed, source) else null
        val found: List<Match>
        val concretes: List<List<PathSegment>>
        if (direct != null) {
            found = direct.map { Match(PathSegment.text(it.path), it.value) }
            concretes = direct.map { it.path }
        } else {
            found = matches(srcPathTrimmed, source)
            concretes = found.map { match ->
                PathSegment.parse(match.path)?.takeIf { it.size == pattern.size }
                    ?: return unchanged
            }
        }
        val target = targetTemplate(dstPathTrimmed, dstWildcards)
        val operands = operands(mapping.operation?.operandPath, source)

        val counters = mutableMapOf<List<Int>, Int>()
        return found.mapIndexed { position, match ->
            val concrete = concretes[position]
            val indexes = wildcardPositions.map { concrete[it].index ?: return unchanged }
            val targetIndexes =
                if (dstWildcards == srcWildcards) {
                    indexes
                } else {
                    val prefix = indexes.take(dstWildcards - 1)
                    val counter = counters.merge(prefix, 1, Int::plus)!! - 1
                    prefix + counter
                }
            PreparedMapping(
                mapping.copy(
                    // JsonPath prints keys unescaped: escape the rare ones it could not read back.
                    source =
                        if (concrete.any { it.needsEscaping }) PathSegment.text(concrete)
                        else match.path,
                    target = replaceWildcards(dstPathTrimmed, targetIndexes),
                    operation = mapping.operation?.withOperandAt(indexes),
                ),
                match.value,
                target?.let { resolve(it, targetIndexes) },
                operands?.invoke(indexes),
                explicitNull = nullsAreExplicit && match.value == null,
            )
        }
    }

    /**
     * The value at the operand [path] for the element at some source indexes, reading [source] once
     * for all of them instead of compiling a path for each; null when there is no operand path, or
     * when its matches cannot be told apart by index, so each element reads its own.
     */
    private fun operands(path: String?, source: DocumentContext): ((List<Int>) -> Lazy<Any?>?)? {
        if (path == null) return null
        val wildcards = countWildcards(path)
        // The same path for every element: read when the first one needs it.
        val whole = lazy { SourceValueExtractor().readOperand(path, source) }
        if (wildcards == 0) return { whole }

        val template = targetTemplate(path, wildcards) ?: return null
        val positions = template.indices.filter { template[it] === PathSegment.WILDCARD }
        val values by lazy { valuesByIndexes(path, source, template.size, positions) }
        return { indexes ->
            if (wildcards > indexes.size) whole
            else values?.let { lazyOf(it[indexes.take(wildcards)]) }
        }
    }

    /** The values [path] matches, by the indexes at [positions]; null if one cannot be told. */
    private fun valuesByIndexes(
        path: String,
        source: DocumentContext,
        size: Int,
        positions: List<Int>,
    ): Map<List<Int>, Any?>? {
        fun indexes(concrete: List<PathSegment>) = positions.map { concrete[it].index }
        val direct = if (directReading) readDirectly(path, source) else null
        val read =
            direct?.map { indexes(it.path) to it.value }
                ?: matches(path, source).map { match ->
                    val concrete =
                        PathSegment.parse(match.path)?.takeIf { it.size == size } ?: return null
                    indexes(concrete) to match.value
                }
        return read.associate { (at, value) -> at.map { it ?: return null } to value }
    }

    private fun readDirectly(path: String, source: DocumentContext): List<DirectMatch>? {
        val compiled = PathSegment.parse(JsonPath.compile(path).path) ?: return null
        return DirectPathReader.read(path, compiled, source.json<Any?>())
    }

    /**
     * The segments of [target], with its [wildcards] `[*]` left to resolve; null when it would not
     * be definite once they are, or when it cannot be split, so each element compiles its own
     * target as before and gets the same error.
     */
    private fun targetTemplate(target: String, wildcards: Int): List<PathSegment>? {
        if (!JsonPath.compile(replaceWildcards(target, List(wildcards) { 0 })).isDefinite) {
            return null
        }
        val segments = PathSegment.parse(JsonPath.compile(target).path) ?: return null
        return segments.takeIf {
            it.count { segment -> segment === PathSegment.WILDCARD } == wildcards
        }
    }

    /** [template] with its wildcards replaced, left to right, by [indexes]. */
    private fun resolve(template: List<PathSegment>, indexes: List<Int>): List<PathSegment> {
        var next = 0
        return template.map {
            if (it === PathSegment.WILDCARD) PathSegment.index(indexes[next++]) else it
        }
    }

    private fun Operation.withOperandAt(indexes: List<Int>): Operation {
        val operand = operandPath ?: return this
        val wildcards = countWildcards(operand)
        if (wildcards == 0 || wildcards > indexes.size) return this
        return copy(operandPath = replaceWildcards(operand, indexes.take(wildcards)))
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

    /** A definite [path] that a path matched, and the [value] it has. */
    private class Match(val path: String, val value: Any?)

    /**
     * What [path] matches in [source], in order: the same paths as [concretePaths], with their
     * values, from one read.
     */
    private fun matches(path: String, source: DocumentContext): List<Match> {
        val found = mutableListOf<Match>()
        val configuration =
            source
                .configuration()
                .addOptions(Option.SUPPRESS_EXCEPTIONS)
                .addEvaluationListeners(
                    {
                        found += Match(it.path(), it.result())
                        EvaluationListener.EvaluationContinuation.CONTINUE
                    },
                )
        JsonPath.using(configuration).parse(source.json<Any?>()).read<Any?>(path)
        return found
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
        val INDEX = Regex("""\[\d+]""")
        val SEGMENT = Regex("""\['(?:[^'\\]|\\.)*'\]|\[[^\]]*\]""")
    }
}
