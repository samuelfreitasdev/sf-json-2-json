package br.com.sf.json2json.transformer.api.domain.exception

open class TransformationSpecValidationException : Exception {
    constructor(cause: Throwable?) : super(cause)

    constructor(message: String?) : super(message)
}
