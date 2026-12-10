package br.com.sf.json2json.transformer

/**
 * One problem found in a spec: a stable [code] and a readable [description]. [mapping] is the
 * index, in `mappings`, of the mapping the problem is in; null when it is not in one mapping, such
 * as a badly named lookup table.
 */
data class ValidationError
@JvmOverloads
constructor(val code: ErrorCode, val description: String, val mapping: Int? = null) {

    override fun toString(): String = "$code: $description"

    internal companion object {
        /** The error [code], with its message filled in with [params]. */
        fun of(code: ErrorCode, vararg params: Any?) = ValidationError(code, code.message(*params))
    }
}
