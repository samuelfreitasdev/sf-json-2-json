package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.validation.ScalarTypeValidator
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.JsonPath

/** This class is responsible only for validating additional transform operations. */
internal class AdditionalTransformValidator : SpecValidationRule<PathMapping> {

    companion object {
        private const val UNARY_OPERATION_PREFIX = "unary"
    }

    override fun validate(input: PathMapping): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()
        val additionalTransform = input.additionalTransform ?: return errors

        val source = input.source
        val additionalSrc = additionalTransform.sourcePath
        val constantSrcValue = additionalTransform.constantSourceValue
        val operator = additionalTransform.operator

        // Validate additional source path syntax
        if (additionalSrc != null) {
            try {
                JsonPath.compile(additionalSrc)
            } catch (ex: RuntimeException) {
                errors.add(
                    JsonPathTransformerValidationError(
                        JsonPathTransformerValidationError.INVALID_JSON_PATH,
                        additionalSrc,
                        ex.message,
                    )
                )
            }
        }

        // Validate operator
        val operatorEnum = validateOperator(operator, errors)

        // Validate constant value
        if (constantSrcValue != null && !ScalarTypeValidator.isScalar(constantSrcValue)) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_CONSTANT_NOT_SCALAR
                )
            )
        }

        // Validate operator with source combinations
        errors.addAll(
            validateOperatorSourceCombinations(
                source,
                operator,
                operatorEnum,
                additionalSrc,
                constantSrcValue,
            )
        )

        return errors
    }

    private fun validateOperator(
        operator: String?,
        errors: MutableList<ValidationError>,
    ): SourceTransform.AllowedOperation? {
        return if (operator != null) {
            try {
                SourceTransform.AllowedOperation.valueOf(operator)
            } catch (_: IllegalArgumentException) {
                errors.add(
                    JsonPathTransformerValidationError(
                        JsonPathTransformerValidationError.INVALID_OPERATOR,
                        operator,
                    )
                )
                null
            }
        } else null
    }

    private fun validateOperatorSourceCombinations(
        source: String?,
        operator: String?,
        operatorEnum: SourceTransform.AllowedOperation?,
        additionalSrc: String?,
        constantSrcValue: Any?,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (additionalSrc != null && operator == null) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.MISSING_OPERATOR,
                    source,
                    additionalSrc,
                )
            )
        }

        // Validate operator with null source
        if (source == null && operator != null) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_OPERATOR_WITH_SRC_NULL,
                    operator,
                )
            )
        }

        // Validate unary operator rules
        if (source != null && operatorEnum?.type?.startsWith(UNARY_OPERATION_PREFIX) == true) {
            if (additionalSrc != null || constantSrcValue != null) {
                errors.add(
                    JsonPathTransformerValidationError(
                        JsonPathTransformerValidationError.INVALID_UNARY_OPERATOR,
                        source,
                        additionalSrc,
                    )
                )
            }
        }

        // Validate transform operand requirements
        errors.addAll(
            validateTransformOperands(
                additionalSrc,
                constantSrcValue,
                operatorEnum,
                operator,
                source,
            )
        )

        return errors
    }

    private fun validateTransformOperands(
        additionalSrc: String?,
        constantSrcValue: Any?,
        operatorEnum: SourceTransform.AllowedOperation?,
        operator: String?,
        source: String?,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (additionalSrc != null && constantSrcValue != null) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_ADDITIONAL_TRANSFORM,
                    constantSrcValue,
                    additionalSrc,
                )
            )
        } else if (
            additionalSrc == null &&
                constantSrcValue == null &&
                operatorEnum?.type?.startsWith(UNARY_OPERATION_PREFIX) != true
        ) {

            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.NULL_ADDITIONAL_TRANSFORM
                )
            )

            if (source != null) {
                errors.add(
                    JsonPathTransformerValidationError(
                        JsonPathTransformerValidationError.MISSING_OPERAND_FOR_BINARY_OPERATOR,
                        operator,
                    )
                )
            }
        }

        return errors
    }
}
