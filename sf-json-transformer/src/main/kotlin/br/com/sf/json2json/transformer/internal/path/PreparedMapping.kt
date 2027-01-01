package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping
import com.jayway.jsonpath.JsonPath

/**
 * A [mapping] to apply, with what is already known about it. For one element of a wildcard mapping,
 * [value] is its source value, read with the other elements (null when it was not read, or read as
 * `null`, so the executor reads it again to tell an explicit `null` from a missing one), and
 * [target] is its target split into segments, and [operand] gives the value at its operand path
 * (null when it was not prepared, so the executor reads the path). [explicitNull] tells that the
 * `null` read is in the input, so the element is not read again. For a mapping that runs as a
 * whole, [source] is its source path and [target] its definite target, both prepared once for every
 * input.
 */
internal class PreparedMapping(
    val mapping: Mapping,
    val value: Any? = null,
    val target: List<PathSegment>? = null,
    val operand: Lazy<Any?>? = null,
    val source: JsonPath? = null,
    val explicitNull: Boolean = false,
)
