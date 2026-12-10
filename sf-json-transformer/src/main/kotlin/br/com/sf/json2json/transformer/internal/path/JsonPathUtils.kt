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
            val segments = PathSegment.parse(path.path) ?: throw notWritable(path.path)
            return deeplySet(json, segments, value)
        }

        /** Sets [value] at the definite path made of [segments], like the other [deeplySet]. */
        fun deeplySet(
            json: DocumentContext,
            segments: List<PathSegment>,
            value: Any?,
        ): LinkedHashMap<String, Any?> {
            if (segments.isEmpty()) throw notWritable("$")

            val root = json.json<LinkedHashMap<String, Any?>>()
            var parent: Any? = root
            for (position in segments.indices) {
                val segment = segments[position]
                val container =
                    segment.containerIn(parent)
                        ?: throw notWritable(PathSegment.text(segments.subList(0, position + 1)))
                if (position == segments.lastIndex) {
                    segment.put(container, value)
                } else {
                    parent = segment.childIn(container, segments[position + 1])
                }
            }
            return root
        }

        private fun notWritable(path: String) = ErrorCode.TARGET_NOT_WRITABLE.failure(path)

        /**
         * The list (for an index) or the object (for a key) this segment is read in, if [parent] is
         * one.
         */
        private fun PathSegment.containerIn(parent: Any?): Any? =
            if (index != null) parent as? MutableList<*> else parent as? MutableMap<*, *>

        /** An empty container that this segment can be written into. */
        private fun PathSegment.newContainer(): Any =
            if (index != null) mutableListOf<Any?>() else linkedMapOf<String, Any?>()

        /**
         * What this segment names in [container], created for [next] when it is missing or `null`.
         */
        @Suppress("UNCHECKED_CAST")
        private fun PathSegment.childIn(container: Any, next: PathSegment): Any? {
            if (index != null) {
                val list = container as MutableList<Any?>
                grow(list) { next.newContainer() }
                return list[index] ?: next.newContainer().also { list[index] = it }
            }
            val map = container as MutableMap<String, Any?>
            return map[key] ?: next.newContainer().also { map[key!!] = it }
        }

        /** Writes [value] at this segment of [container]. */
        @Suppress("UNCHECKED_CAST")
        private fun PathSegment.put(container: Any, value: Any?) {
            if (index != null) {
                val list = container as MutableList<Any?>
                grow(list) { null }
                list[index] = value
            } else {
                (container as MutableMap<String, Any?>)[key!!] = value
            }
        }

        /** Adds [gap]s to [list] until it has this segment's index. */
        private fun PathSegment.grow(list: MutableList<Any?>, gap: () -> Any?) {
            while (list.size <= index!!) list.add(gap())
        }
    }
}
