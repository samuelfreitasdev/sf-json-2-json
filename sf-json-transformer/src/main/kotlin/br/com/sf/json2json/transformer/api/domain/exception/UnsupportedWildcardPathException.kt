package br.com.sf.json2json.transformer.api.domain.exception

class UnsupportedWildcardPathException : TransformationSpecValidationException {
    constructor(cause: Throwable?) : super(cause)

    constructor(message: String?) : super(message)
}
