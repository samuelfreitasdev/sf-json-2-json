package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil.isArrayWildCard
import br.com.sf.json2json.transformer.internal.path.PathSegment
import br.com.sf.json2json.transformer.internal.path.PreparedMapping
import com.jayway.jsonpath.JsonPath

/**
 * A mapping of a valid spec, with how it runs decided once instead of for every input.
 *
 * @property index the mapping's position in the spec, kept for the trace.
 */
internal class CompiledMapping(val index: Int, val mapping: Mapping) {

    private val source: JsonPath? = mapping.source?.let(JsonPath::compile)
    private val target: JsonPath = JsonPath.compile(mapping.target)

    val kind: Kind =
        when {
            isListFill(mapping) -> Kind.LIST_FILL
            isWildcardExpansion() -> Kind.WILDCARD_EXPANSION
            else -> Kind.SINGLE
        }

    /**
     * The mapping of a [Kind.SINGLE] run, with its paths compiled: they are the same for every
     * input. A target that is not definite is left to the run, which reports it.
     */
    val prepared: PreparedMapping? =
        if (kind != Kind.SINGLE) null
        else
            PreparedMapping(
                mapping,
                target = if (target.isDefinite) PathSegment.parse(target.path) else null,
                source = source,
            )

    private fun isWildcardExpansion(): Boolean =
        source != null &&
            !source.isDefinite &&
            !target.isDefinite &&
            isArrayWildCard(mapping.source!!) &&
            isArrayWildCard(mapping.target)

    enum class Kind {
        /** A constant with wildcards in its target, written into the elements already output. */
        LIST_FILL,
        /** Wildcards on both sides, expanded into one definite mapping per source element. */
        WILDCARD_EXPANSION,
        /** Read once and written once (a definite path, a deep scan, a filter or a constant). */
        SINGLE,
    }

    companion object {
        /**
         * The mappings of [mappings] in the order they run: a constant that fills a list has no
         * source to tell how many elements there are, so it runs after the others, over the
         * elements they put in the output.
         */
        fun inRunOrder(mappings: List<Mapping>): List<CompiledMapping> =
            mappings.mapIndexed(::CompiledMapping).sortedBy {
                it.kind == Kind.LIST_FILL
            } // stable: spec order within each group

        private fun isListFill(mapping: Mapping): Boolean =
            mapping.source == null && isArrayWildCard(mapping.target)
    }
}
