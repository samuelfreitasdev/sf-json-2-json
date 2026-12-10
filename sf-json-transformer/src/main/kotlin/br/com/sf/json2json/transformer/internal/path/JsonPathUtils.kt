package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.transformer.ErrorCode
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath

/** Writes values at definite paths, creating the objects and lists on the way. */
internal class JsonPathUtils {

    companion object {
        /**
         * Sets [value] at [path], creating missing parents: an object, or a list when the next
         * segment is an index. JsonPath's own `set` does nothing when a parent is missing.
         *
         * It walks the document's maps and lists directly. Going through JsonPath for each prefix
         * of the path compiled and read it again from the root, once per level and per value
         * written, and contended on JsonPath's shared path cache when documents ran in parallel.
         *
         * A missing or `null` parent is replaced by the container the next segment needs. A list
         * grows up to the index: its gaps are `null` when it holds the values written, and empty
         * containers otherwise, so deeper segments can be created in them.
         */
        fun deeplySet(
            json: DocumentContext,
            path: JsonPath,
            value: Any?,
        ): LinkedHashMap<String, Any?> {
            if (!path.isDefinite) {
                throw ErrorCode.TARGET_NOT_DEFINITE.failure(path.path)
            }
            val segments = segments(path.path)
            if (segments.isEmpty()) throw notWritable("$")

            val root = json.json<LinkedHashMap<String, Any?>>()
            var parent: Any? = root
            var at = "$"
            for ((position, segment) in segments.withIndex()) {
                at += segment.text
                val next = segments.getOrNull(position + 1)
                parent =
                    if (next == null) {
                        segment.set(parent, value, at)
                        null
                    } else {
                        segment.child(parent, next, at)
                    }
            }
            return root
        }

        private fun notWritable(path: String) = ErrorCode.TARGET_NOT_WRITABLE.failure(path)

        /**
         * Splits a compiled path (`$['a b']["c.d"][0]`) into its fields and indexes. JsonPath
         * quotes a key there without escaping it (`$['it's']`), so a key ends at the quote that
         * closes its bracket.
         */
        private fun segments(compiled: String): List<Segment> {
            val segments = mutableListOf<Segment>()
            var at = 1 // after the `$`
            while (at < compiled.length) {
                val quote = compiled[at + 1]
                if (quote == '\'' || quote == '"') {
                    val end = compiled.indexOf("$quote]", at + 2)
                    segments += Segment(key = compiled.substring(at + 2, end))
                    at = end + 2
                } else {
                    val end = compiled.indexOf(']', at)
                    segments += Segment(index = compiled.substring(at + 1, end).toInt())
                    at = end + 1
                }
            }
            return segments
        }

        /** A field [key] or a list [index] of a path. */
        private class Segment(val key: String? = null, val index: Int? = null) {
            /** The segment as JsonPath reads it back, for messages: `['it\'s']`, `[0]`. */
            val text =
                if (key == null) "[$index]"
                else "['" + key.replace("\\", "\\\\").replace("'", "\\'") + "']"

            /** An empty container that this segment can be written into. */
            fun newContainer(): Any =
                if (index != null) mutableListOf<Any?>() else linkedMapOf<String, Any?>()

            /**
             * The container this segment names in [parent], created for [next] when it is missing
             * or `null`. [at] is the path up to this segment, for the error.
             */
            fun child(parent: Any?, next: Segment, at: String): Any {
                if (index != null) {
                    val list = listIn(parent, at)
                    grow(list) { next.newContainer() }
                    return list[index] ?: next.newContainer().also { list[index] = it }
                }
                val map = mapIn(parent, at)
                return map[key] ?: next.newContainer().also { map[key!!] = it }
            }

            /** Writes [value] at this segment of [parent]. */
            fun set(parent: Any?, value: Any?, at: String) {
                if (index != null) {
                    val list = listIn(parent, at)
                    grow(list) { null }
                    list[index] = value
                } else {
                    mapIn(parent, at)[key!!] = value
                }
            }

            /** Adds [gap]s to [list] until it has this segment's index. */
            private fun grow(list: MutableList<Any?>, gap: () -> Any?) {
                while (list.size <= index!!) list.add(gap())
            }

            @Suppress("UNCHECKED_CAST")
            private fun listIn(parent: Any?, at: String): MutableList<Any?> =
                parent as? MutableList<Any?> ?: throw notWritable(at)

            @Suppress("UNCHECKED_CAST")
            private fun mapIn(parent: Any?, at: String): MutableMap<String, Any?> =
                parent as? MutableMap<String, Any?> ?: throw notWritable(at)
        }
    }
}
