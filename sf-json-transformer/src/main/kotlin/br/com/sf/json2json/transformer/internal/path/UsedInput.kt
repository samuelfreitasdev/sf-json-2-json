package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping
import com.jayway.jsonpath.JsonPath

/**
 * The part of an input the mappings can read, as a tree of field names and list elements, so the
 * rest is not copied.
 */
internal class UsedInput private constructor() {
    private val fields = HashMap<String, UsedInput>()
    private var elements: UsedInput? = null

    /** Everything from here down is read. */
    private var whole = false

    /** A copy of [value] holding what is read of it. */
    fun copy(value: Any?): Any? =
        when (value) {
            is Map<*, *> -> copyFields(value)
            is List<*> -> {
                // A name asked of a list is not something to guess about: keep the list whole.
                val element = elements.takeIf { !whole && fields.isEmpty() } ?: ALL
                value.mapTo(ArrayList(value.size)) { element.copy(it) }
            }
            else -> value
        }

    private fun copyFields(map: Map<*, *>): Map<String, Any?> {
        val copy = LinkedHashMap<String, Any?>()
        // `[*]` reads every field of an object; with a name too, keep the object whole.
        val each = elements
        for ((name, value) in map) {
            val key = name.toString()
            val used =
                when {
                    whole || (each != null && fields.isNotEmpty()) -> ALL
                    else -> each ?: fields[key] ?: continue
                }
            copy[key] = used.copy(value)
        }
        return copy
    }

    private fun add(segments: List<PathSegment>) {
        var node = this
        for (segment in segments) {
            node =
                segment.key?.let { node.fields.getOrPut(it, ::UsedInput) }
                    ?: node.elements
                    ?: UsedInput().also { node.elements = it }
        }
        node.whole = true
    }

    companion object {
        /** An input read whole. */
        val ALL = UsedInput().apply { whole = true }

        /**
         * What [mappings] read: [ALL] when any of their paths is not simple (see
         * [DirectPathReader.simpleSegments]).
         */
        fun of(mappings: List<Mapping>): UsedInput {
            val used = UsedInput()
            for (mapping in mappings) {
                for (path in
                    listOfNotNull(mapping.source) + mapping.steps.mapNotNull { it.operandPath }) {
                    val compiled = JsonPath.compile(path).path
                    used.add(DirectPathReader.simpleSegments(path, compiled) ?: return ALL)
                }
            }
            return used
        }
    }
}
