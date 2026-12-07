package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/** A parsed spec. Its structure belongs to the [TransformationProvider] that made it. */
interface TransformationSpec {
    /** The spec's model, as the provider defines it. */
    fun get(): Any?

    /** Every problem found in the spec; empty when it is valid. */
    fun validate(): List<ValidationError>
}
