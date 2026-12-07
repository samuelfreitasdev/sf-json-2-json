package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonPathTransformationSpec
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
            throw TransformationSpecValidationException(ex)
        }
    }

    private fun validateSpecification(spec: JsonPathTransformationSpec) {
        val errors = spec.validate()
        if (errors.isNotEmpty()) {
            throw TransformationSpecValidationException(stringifyErrors(errors))
        }
    }

    /** One line per error, `CODE: description`, so the message reads well in logs and the UI. */
    private fun stringifyErrors(errors: List<ValidationError>): String =
        errors.joinToString("\n") { "${it.errorCode}: ${it.description}" }
}
