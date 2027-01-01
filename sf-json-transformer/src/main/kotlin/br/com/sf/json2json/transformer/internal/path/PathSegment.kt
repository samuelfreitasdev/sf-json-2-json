package br.com.sf.json2json.transformer.internal.path

/** A field [key] or a list [index] of a path, or a [WILDCARD] (`[*]`) still to be resolved. */
internal class PathSegment private constructor(val key: String?, val index: Int?) {

    /** Whether [toString] escapes the key: it has an apostrophe or a backslash. */
    val needsEscaping: Boolean
        get() = key != null && (key.contains('\'') || key.contains('\\'))

    /**
     * The segment in JsonPath syntax, escaped so that JsonPath reads it back: `['it\'s']`, `[0]`.
     */
    override fun toString(): String = cached ?: text().also { cached = it }

    /** Built once: a field segment is shared by every element a path matches. */
    private var cached: String? = null

    private fun text(): String =
        when {
            key != null -> "['" + key.replace("\\", "\\\\").replace("'", "\\'") + "']"
            index != null -> "[$index]"
            else -> "[*]"
        }

    companion object {
        val WILDCARD = PathSegment(null, null)

        fun key(key: String) = PathSegment(key, null)

        fun index(index: Int): PathSegment = SMALL.getOrNull(index) ?: PathSegment(null, index)

        /** The first indexes, shared: most lists are short, and a segment never changes. */
        private val SMALL = Array(1024) { PathSegment(null, it) }

        /** [segments] as a path in JsonPath syntax: `$['a'][0]`. */
        fun text(segments: List<PathSegment>): String = segments.joinToString("", prefix = "$")

        /**
         * Splits a path as JsonPath prints a compiled one (`$['a b']["c.d"][0][*]`) into its
         * segments, without compiling it again. Null when it has another kind of segment (a filter,
         * a slice, a deep scan). JsonPath prints keys unescaped (`$['it's']`), so a key ends at the
         * quote that closes its bracket, and several keys in one bracket (`['a','b']`) read as one
         * key.
         */
        fun parse(compiled: String): List<PathSegment>? {
            if (!compiled.startsWith("$")) return null
            val segments = ArrayList<PathSegment>()
            var at = 1 // after the `$`
            while (at < compiled.length) {
                if (compiled[at] != '[' || at + 1 == compiled.length) return null
                val quote = compiled[at + 1]
                if (quote == '\'' || quote == '"') {
                    val end = closingQuote(compiled, quote, at + 2)
                    if (end < 0) return null
                    segments += key(compiled.substring(at + 2, end))
                    at = end + 2
                } else {
                    val end = compiled.indexOf(']', at)
                    if (end < 0) return null
                    segments +=
                        if (end == at + 2 && quote == '*') WILDCARD
                        else index(compiled, at + 1, end) ?: return null
                    at = end + 1
                }
            }
            return segments
        }

        /** The number written in [path] from [start] to [end], or null when it is not one. */
        private fun index(path: String, start: Int, end: Int): PathSegment? {
            val negative = path[start] == '-'
            var at = if (negative) start + 1 else start
            if (at == end || end - at > 9) return null
            var number = 0
            while (at < end) {
                val digit = path[at++] - '0'
                if (digit !in 0..9) return null
                number = number * 10 + digit
            }
            return index(if (negative) -number else number)
        }

        /** Where the [quote] that is followed by `]` is in [path], from [from]; -1 if none. */
        private fun closingQuote(path: String, quote: Char, from: Int): Int {
            var at = path.indexOf(quote, from)
            while (at >= 0 && at + 1 < path.length && path[at + 1] != ']') {
                at = path.indexOf(quote, at + 1)
            }
            return if (at >= 0 && at + 1 < path.length) at else -1
        }
    }
}
