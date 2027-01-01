package br.com.sf.json2json.transformer.internal.path

/** A value of the input and the segments of the definite path it is at. */
internal class DirectMatch(val path: List<PathSegment>, val value: Any?)

/**
 * Reads a simple wildcard path by walking the parsed input, instead of asking JsonPath for the
 * paths it matched as text and splitting them back into segments. A prototype: it answers only what
 * it is sure to read as JsonPath does, and otherwise returns null so that JsonPath reads the path.
 */
internal object DirectPathReader {

    /**
     * Dotted or quoted field names, list indexes and `[*]`: no filters, deep scans or functions.
     */
    private val SIMPLE = Regex("""\$(\.[A-Za-z_][A-Za-z0-9_-]*|\['[^'\\,]*']|\[\d{1,9}]|\[\*])+""")

    /**
     * What the [compiled] form of [path] matches in [root], in order; null when the path is not
     * simple, or a `[*]` meets an object, which JsonPath reads field by field.
     */
    fun read(path: String, compiled: List<PathSegment>, root: Any?): List<DirectMatch>? {
        if (!SIMPLE.matches(path) || (root !is Map<*, *> && root !is List<*>)) return null
        val found = ArrayList<DirectMatch>()
        val current = ArrayList<PathSegment>(compiled.size)
        return found.takeIf { walk(root, compiled, current, found) }
    }

    private fun walk(
        node: Any?,
        pattern: List<PathSegment>,
        current: MutableList<PathSegment>,
        found: MutableList<DirectMatch>,
    ): Boolean {
        if (current.size == pattern.size) {
            found += DirectMatch(ArrayList(current), node)
            return true
        }
        val segment = pattern[current.size]
        fun step(child: Any?, by: PathSegment): Boolean {
            current += by
            val read = walk(child, pattern, current, found)
            current.removeAt(current.lastIndex)
            return read
        }
        val key = segment.key
        val index = segment.index
        return when {
            key != null -> node !is Map<*, *> || !node.containsKey(key) || step(node[key], segment)
            index != null ->
                node !is List<*> || index !in node.indices || step(node[index], segment)
            node is List<*> -> node.indices.all { step(node[it], PathSegment.index(it)) }
            else -> node !is Map<*, *>
        }
    }
}
