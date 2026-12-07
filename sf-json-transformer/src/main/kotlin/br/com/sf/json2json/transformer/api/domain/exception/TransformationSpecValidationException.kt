package br.com.sf.json2json.transformer.api.domain.exception

/**
 * The spec is not valid, and nothing was transformed. [errors] lists every problem found; the
 * message has one line per error, `CODE: description`.
 */
class TransformationSpecValidationException(
    val errors: List<ValidationError>,
    cause: Throwable? = null,
) : Exception(errors.joinToString("\n"), cause)
