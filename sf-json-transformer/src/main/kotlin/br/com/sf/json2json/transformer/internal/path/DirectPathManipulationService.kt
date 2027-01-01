package br.com.sf.json2json.transformer.internal.path

import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Reads the paths [DirectPathReader] can walk by itself, and leaves the others to JsonPath. */
internal class DirectPathManipulationService : PathManipulationService() {

    override fun matches(path: String, size: Int, source: DocumentContext): List<Match>? =
        readDirectly(path, source) ?: super.matches(path, size, source)

    private fun readDirectly(path: String, source: DocumentContext): List<Match>? {
        // With this option a missing leaf matches too, which only JsonPath does.
        if (Option.DEFAULT_PATH_LEAF_TO_NULL in source.configuration().options) return null
        val compiled = PathSegment.parse(JsonPath.compile(path).path) ?: return null
        return DirectPathReader.read(path, compiled, source.json<Any?>())
    }
}
