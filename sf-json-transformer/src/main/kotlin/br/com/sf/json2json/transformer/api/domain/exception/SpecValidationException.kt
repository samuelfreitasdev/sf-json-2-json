package br.com.sf.json2json.transformer.api.domain.exception

/**
 * The spec is not valid, and nothing was transformed. [errors] lists every problem found; the
 * message has one line per error, `CODE: description`.
 */
class SpecValidationException(val errors: List<ValidationError>, cause: Throwable? = null) :
    Json2JsonException(errors.joinToString("\n"), cause)
