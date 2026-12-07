package br.com.sf.json2json.transformer.api.domain.exception

import com.jayway.jsonpath.JsonPathException

/**
 * A mapping could not be applied to the input, such as an operator given a value of the wrong type
 * or a target below a value that is not an object. The spec itself was valid.
 */
class TransformationException : JsonPathException {
    constructor(cause: Throwable?) : super(cause)

    constructor(message: String?) : super(message)

    constructor(message: String?, cause: Throwable?) : super(message, cause)
}
