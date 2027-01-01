package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.Operation
import com.jayway.jsonpath.JsonPath

/**
 * A [mapping] to apply, with what is already known about it. For one element of a wildcard mapping,
 * [value] is its source value, read with the other elements (null when it was not read, or read as
 * `null`, so the executor reads it again to tell an explicit `null` from a missing one), and
 * [target] is its target split into segments, and [operands] give the values at the operand paths
 * of its [steps] (null when it was not prepared, so the executor reads the path). [explicitNull]
 * tells that the `null` read is in the input, so the element is not read again. For a mapping that
 * runs as a whole, [source] is its source path and [target] its definite target, both prepared once
 * for every input.
 *
 * The elements of a wildcard mapping share its [mapping]: each has its own [sourcePath] and the
 * indexes of its wildcards, and the paths with those indexes are written only when asked for.
 */
internal class PreparedMapping(
    val mapping: Mapping,
    val value: Any? = null,
    val target: List<PathSegment>? = null,
    val operands: List<Lazy<Any?>?> = emptyList(),
    val source: JsonPath? = null,
    val explicitNull: Boolean = false,
    val sourcePath: String? = mapping.source,
    private val sourceIndexes: List<Int> = emptyList(),
    private val targetIndexes: List<Int> = emptyList(),
) {
    /** The target path of this mapping, or of this element. */
    val targetPath: String
        get() = replaceWildcards(mapping.target, targetIndexes)

    /** The operations, with the `[*]` of their operand paths resolved for this element. */
    val steps: List<Operation>
        get() = mapping.steps.map(::resolve)

    /** This mapping, or this element, as a mapping of its own. */
    fun toMapping(): Mapping =
        mapping.copy(
            source = sourcePath,
            target = targetPath,
            operation = mapping.operation?.let(::resolve),
            operations = mapping.operations?.map(::resolve),
        )

    /** [operation] with the `[*]` of its operand path resolved for this element. */
    fun resolve(operation: Operation): Operation {
        val operand = operation.operandPath ?: return operation
        val wildcards = countWildcards(operand)
        if (wildcards == 0 || wildcards > sourceIndexes.size) return operation
        return operation.copy(
            operandPath = replaceWildcards(operand, sourceIndexes.take(wildcards)),
        )
    }
}

/** The operations a mapping applies, in order. */
internal val Mapping.steps: List<Operation>
    get() = operations ?: listOfNotNull(operation)

internal const val WILDCARD = "[*]"

internal fun countWildcards(path: String): Int =
    path.windowed(WILDCARD.length).count { it == WILDCARD }

/** Replaces each `[*]` of [path], left to right, with the corresponding entry of [indexes]. */
private fun replaceWildcards(path: String, indexes: List<Int>): String {
    if (indexes.isEmpty()) return path
    val result = StringBuilder()
    var from = 0
    for (index in indexes) {
        val at = path.indexOf(WILDCARD, from)
        result.append(path, from, at).append('[').append(index).append(']')
        from = at + WILDCARD.length
    }
    return result.append(path, from, path.length).toString()
}
