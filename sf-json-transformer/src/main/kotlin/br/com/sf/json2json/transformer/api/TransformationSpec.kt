package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * A Tagging interface used to designate the Transformation Specification. The details of the Spec
 * are a Property of the Provider.
 */
interface TransformationSpec {
    /**
     * @return the Transformation Spec Object. The exact structure of the spec is a choice of the
     *   Provider.
     */
    fun get(): Any?

    /** @return a list of Validation Errors in the TransformationSpec */
    fun validate(): List<ValidationError>
}
