package br.com.sf.json2json.transformer.api.domain.exception

/**
 * Every error the library raises: [SpecValidationException] for an invalid spec, and
 * [TransformationException] for a valid spec that cannot be applied to an input. Both are
 * unchecked, and their codes are [ErrorCode]s.
 */
sealed class Json2JsonException(message: String, cause: Throwable?) :
    RuntimeException(message, cause)
