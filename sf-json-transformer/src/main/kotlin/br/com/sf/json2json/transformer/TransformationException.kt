package br.com.sf.json2json.transformer

/**
 * A mapping could not be applied to the input, such as an operator given a value of the wrong type
 * or a target below a value that is not an object. The spec itself was valid; [code] says what went
 * wrong, and [mapping] is the index, in `mappings`, of the mapping that failed (null when no
 * mapping did, as when a processor fails).
 */
class TransformationException
@JvmOverloads
constructor(
    val code: ErrorCode,
    message: String,
    cause: Throwable? = null,
    val mapping: Int? = null,
) : Json2JsonException(message, cause) {

    /** This failure, said to come from the mapping at [index] unless it already names one. */
    internal fun inMapping(index: Int): TransformationException =
        if (mapping != null) this
        else
            TransformationException(code, message.orEmpty(), cause, index).also {
                it.stackTrace = stackTrace
            }
}
