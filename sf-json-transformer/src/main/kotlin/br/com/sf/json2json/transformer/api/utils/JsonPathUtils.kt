package br.com.sf.json2json.transformer.api.utils

import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.InvalidModificationException
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import kotlin.math.max

/** Based in a code from: https://github.com/json-path/JsonPath/issues/256 */
internal class JsonPathUtils {

    companion object {
        /**
         * Set the value a the given path, creating the parent property is necessary. This differs
         * from {@link JsonPath} methods which do nothing if the parent is absent.
         */
        fun deeplySet(
            json: DocumentContext,
            path: JsonPath,
            value: Any?,
        ): LinkedHashMap<String, Any?> {
            if (!path.isDefinite) {
                throw TransformationException(
                    JsonPathTransformerValidationError.getStringFromBundle(
                        JsonPathTransformerValidationError.TARGET_NOT_DEFINITE,
                        path.path,
                    )
                )
            }

            // The compiled path is in bracket notation (`$['a b']['c.d'][0]`), so keys with
            // spaces, dots or quotes survive; keep that notation while walking it.
            val parts = SEGMENT.findAll(path.path).toList()

            var currentPath = "$"
            var prevPath: String

            // traverse the JSON path and create parent if it doesn't already exist
            for ((position, segment) in parts.withIndex()) {
                val quotedKey = segment.groups[1]?.value
                val isNodeArray = quotedKey == null
                val node = if (isNodeArray) segment.groupValues[2] else unescape(quotedKey!!)

                prevPath = currentPath
                currentPath =
                    if (isNodeArray) "$currentPath[$node]" else "$currentPath['$quotedKey']"

                val nodeValue = readOrNull(json, currentPath)

                /**
                 * if element is an array, then do the following
                 * 1. if there is existing array, check if it has enough capacity, if not expand it
                 * 2. create a new array with an initial capacity if none exists yet
                 */
                if (isNodeArray) {
                    val nodeIndex = node.toInt()
                    var expandSize = nodeIndex + 1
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
                    val isLeafArray = segment == parts.last()
                    repeat(expandSize) {
                        arrayNode.add(if (isLeafArray) null else linkedMapOf<String, Any?>())
                    }

                    // set the array back to the json
                    json.set(prevPath, arrayNode)
                } else if (nodeValue == null) {
                    try {
                        // a list when the next segment is an index, so it is extended above
                        val isListNext = parts.getOrNull(position + 1)?.groups?.get(1) == null
                        val created: Any =
                            if (isListNext && position < parts.lastIndex) mutableListOf<Any?>()
                            else linkedMapOf<String, Any?>()
                        json.put(prevPath, node, created)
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
            TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.TARGET_NOT_WRITABLE,
                    path,
                ),
                cause,
            )

        /** `['quoted key']` (group 1, still escaped) or `[index]` (group 2). */
        private val SEGMENT = Regex("""\['((?:[^'\\]|\\.)*)'\]|\[(\d+)\]""")

        private fun unescape(key: String): String = key.replace(Regex("""\\(.)"""), "$1")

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
