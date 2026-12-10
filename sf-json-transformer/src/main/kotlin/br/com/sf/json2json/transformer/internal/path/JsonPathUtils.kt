package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.transformer.ErrorCode
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.InvalidModificationException
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import kotlin.math.max

/** Writes values at definite paths, creating the objects and lists on the way. */
internal class JsonPathUtils {

    companion object {
        /**
         * Sets [value] at [path], creating missing parents (objects, or lists when the next segment
         * is an index). JsonPath's own `set` does nothing when a parent is missing.
         */
        fun deeplySet(
            json: DocumentContext,
            path: JsonPath,
            value: Any?,
        ): LinkedHashMap<String, Any?> {
            if (!path.isDefinite) {
                throw ErrorCode.TARGET_NOT_DEFINITE.failure(path.path)
            }

            val parts = segments(path.path)

            var currentPath = "$"
            var prevPath: String

            // traverse the JSON path and create parent if it doesn't already exist
            for ((position, segment) in parts.withIndex()) {
                val isNodeArray = segment.index != null

                prevPath = currentPath
                currentPath += segment.text

                val nodeValue = readOrNull(json, currentPath)

                /**
                 * if element is an array, then do the following
                 * 1. if there is existing array, check if it has enough capacity, if not expand it
                 * 2. create a new array with an initial capacity if none exists yet
                 */
                if (isNodeArray) {
                    var expandSize = segment.index!! + 1
                    var arrayNode: MutableList<Any?>?

                    val prevNodeValue = readOrNull(json, prevPath)
                    if (prevNodeValue is MutableList<*>) {
                        arrayNode = prevNodeValue as MutableList<Any?>?
                        // re-adjust expand size to account for existing size
                        expandSize = max(expandSize - arrayNode!!.size, 0)
                    } else if (prevNodeValue == null) {
                        arrayNode = mutableListOf()
                    } else {
                        // an index into an object or a value would replace what is there
                        throw notWritable(currentPath, null)
                    }

                    // expand the array: gaps in a list of values stay null, gaps in a list of
                    // objects become empty objects so deeper segments can be created in them
                    val isLeafArray = position == parts.lastIndex
                    repeat(expandSize) {
                        arrayNode.add(if (isLeafArray) null else linkedMapOf<String, Any?>())
                    }

                    // set the array back to the json
                    json.set(prevPath, arrayNode)
                } else if (nodeValue == null) {
                    try {
                        // a list when the next segment is an index, so it is extended above
                        val isListNext = parts.getOrNull(position + 1)?.index != null
                        val created: Any =
                            if (isListNext && position < parts.lastIndex) mutableListOf<Any?>()
                            else linkedMapOf<String, Any?>()
                        json.put(prevPath, segment.key, created)
                    } catch (ex: InvalidModificationException) {
                        throw notWritable(currentPath, ex)
                    }
                }
            }

            // all the missing path should be created already, now just set it
            json.set(path, value)

            return json.json()
        }

        private fun notWritable(path: String, cause: Exception?) =
            ErrorCode.TARGET_NOT_WRITABLE.failure(path, cause = cause)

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
            /** The segment as JsonPath reads it back: `['it\'s']`, `[0]`. */
            val text =
                if (key == null) "[$index]"
                else "['" + key.replace("\\", "\\\\").replace("'", "\\'") + "']"
        }

        /**
         * Reads [path] returning `null` when it does not exist, regardless of whether the
         * configuration has [com.jayway.jsonpath.Option.SUPPRESS_EXCEPTIONS] enabled.
         */
        private fun readOrNull(json: DocumentContext, path: String): Any? =
            try {
                json.read<Any?>(path)
            } catch (_: PathNotFoundException) {
                null
            }
    }
}
