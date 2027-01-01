package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping

/**
 * A [mapping] to apply, with what is already known about it. For one element of a wildcard mapping,
 * [value] is its source value, read with the other elements (null when it was not read, or read as
 * `null`, so the executor reads it again to tell an explicit `null` from a missing one), and
 * [target] is its target split into segments. [explicitNull] tells that the `null` read is in the
 * input, so the element is not read again.
 */
internal class PreparedMapping(
    val mapping: Mapping,
    val value: Any? = null,
    val target: List<PathSegment>? = null,
    val explicitNull: Boolean = false,
)
