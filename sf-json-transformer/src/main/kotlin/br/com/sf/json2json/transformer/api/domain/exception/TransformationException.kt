package br.com.sf.json2json.transformer.api.domain.exception

import com.jayway.jsonpath.JsonPathException

class TransformationException : JsonPathException {
    constructor(cause: Throwable?) : super(cause)

    constructor(message: String?) : super(message)
}
