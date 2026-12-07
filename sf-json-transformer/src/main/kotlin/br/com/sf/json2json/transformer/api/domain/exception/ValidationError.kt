package br.com.sf.json2json.transformer.api.domain.exception

/** One problem found in a spec: a stable [code] and a readable [description]. */
data class ValidationError(val code: ErrorCode, val description: String) {

    override fun toString(): String = "$code: $description"

    internal companion object {
        /** The error [code], with its message filled in with [params]. */
        fun of(code: ErrorCode, vararg params: Any?) = ValidationError(code, code.message(*params))
    }
}
