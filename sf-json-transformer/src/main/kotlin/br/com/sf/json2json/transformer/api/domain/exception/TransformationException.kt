package br.com.sf.json2json.transformer.api.domain.exception

/**
 * A mapping could not be applied to the input, such as an operator given a value of the wrong type
 * or a target below a value that is not an object. The spec itself was valid; [code] says what went
 * wrong.
 */
class TransformationException(val code: ErrorCode, message: String, cause: Throwable? = null) :
    Json2JsonException(message, cause)
