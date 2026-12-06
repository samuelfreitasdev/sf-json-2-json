package br.com.sf.json2json.transformer.api.utils

import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTargetException
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.InvalidModificationException
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import kotlin.math.max

/** Based in a code from: https://github.com/json-path/JsonPath/issues/256 */
class JsonPathUtils {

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
            assert(path.isDefinite) { "Path must be absolute: ${path.path}" }

            //            json
            //                .configuration()
            //                .addOptions(Option.SUPPRESS_EXCEPTIONS)
            //                .mappingProvider(JacksonMappingProvider())
            //                .jsonProvider(JacksonJsonProvider())

            val parts: List<String> =
                path.path
                    .replace("(]\\[)|\\[|]".toRegex(), ".")
                    .replace("[$']".toRegex(), "")
                    .split(".")
                    .filter { it.isNotEmpty() }

            var currentPath = "$"
            var prevPath: String

            // traverse the JSON path and create parent if it doesn't already exist
            for (i in parts.indices) {
                val node = parts[i]
                val isNodeArray = parts[i].all { it.isDigit() }

                prevPath = currentPath
                currentPath =
                    if (isNodeArray) "$currentPath[$node]" else currentPath + "." + parts[i]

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
                    } else {
                        arrayNode = mutableListOf()
                    }

                    // expand the array
                    repeat(expandSize) { arrayNode.add(linkedMapOf<String, Any?>()) }

                    // set the array back to the json
                    json.set(prevPath, arrayNode)
                } else if (nodeValue == null) {
                    try {
                        json.put(prevPath, node, hashMapOf<String, Any?>())
                    } catch (ex: InvalidModificationException) {
                        throw JsonPathTargetException("Fail to set path $currentPath", ex)
                    }
                }
            }

            // all the missing path should be created already, now just set it
            json.set(path, value)

            return json.json()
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
