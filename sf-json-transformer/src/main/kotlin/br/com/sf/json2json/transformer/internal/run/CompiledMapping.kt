package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil.isArrayWildCard
import com.jayway.jsonpath.JsonPath

/**
 * A mapping of a valid spec, with how it runs decided once instead of for every input.
 *
 * @property index the mapping's position in the spec, kept for the trace.
 */
internal class CompiledMapping(val index: Int, val mapping: Mapping) {

    val kind: Kind =
        when {
            isListFill(mapping) -> Kind.LIST_FILL
            isWildcardExpansion(mapping) -> Kind.WILDCARD_EXPANSION
            else -> Kind.SINGLE
        }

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

        private fun isWildcardExpansion(mapping: Mapping): Boolean {
            val source = mapping.source ?: return false
            return !JsonPath.compile(source).isDefinite &&
                !JsonPath.compile(mapping.target).isDefinite &&
                isArrayWildCard(source) &&
                isArrayWildCard(mapping.target)
        }
    }
}
