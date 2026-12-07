package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/** Interface for validation rules. */
internal interface SpecValidationRule<T> {
    fun validate(input: T): List<ValidationError>
}
