package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonPathTransformationSpec
import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.Configuration

/** Handles parsing and validation of transformation specifications. */
internal class SpecificationParser {

    fun parseAndValidate(input: String, configuration: Configuration): JsonPathTransformationSpec {
        val spec = parseSpecification(input, configuration)
        validateSpecification(spec)
        return spec
    }

    private fun parseSpecification(
        input: String,
        configuration: Configuration,
    ): JsonPathTransformationSpec {
        return try {
            val model =
                configuration
                    .mappingProvider()
                    .map(
                        configuration.jsonProvider().parse(input),
                        TransformationModel::class.java,
                        configuration,
                    )
            JsonPathTransformationSpec(model)
        } catch (ex: Exception) {
            val error = ValidationError.of(ErrorCode.INVALID_SPEC, ex.message)
            throw TransformationSpecValidationException(listOf(error), ex)
        }
    }

    private fun validateSpecification(spec: JsonPathTransformationSpec) {
        val errors = spec.validate()
        if (errors.isNotEmpty()) {
            throw TransformationSpecValidationException(errors)
        }
    }
}
