package br.com.sf.json2json.transformer.api.domain.exception

/** The spec is not valid; the message lists every error found. Nothing was transformed. */
open class TransformationSpecValidationException : Exception {
    constructor(cause: Throwable?) : super(cause)

    constructor(message: String?) : super(message)
}
