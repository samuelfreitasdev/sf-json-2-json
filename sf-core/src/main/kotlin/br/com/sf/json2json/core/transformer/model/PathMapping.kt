package br.com.sf.json2json.core.transformer.model

/**
 * Source is optional if there is a constantSourceValue Treating source as optional allows us to
 * create new values in the target without any reference to the source document.
 */
data class PathMapping(
    val source: String? = null,
    val target: String,
    val lookupTable: String? = null,
    var additionalTransform: SourceTransform? = null,
) {
    override fun toString(): String {
        return " PathMapping [source = " +
            source +
            ", target = " +
            target +
            ", additionalTransform = " +
            additionalTransform +
            "]"
    }
}
