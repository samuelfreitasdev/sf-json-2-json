package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.api.components.transformation.operator.Operator
import br.com.sf.json2json.transformer.api.components.transformation.operator.OperatorRegistry
import br.com.sf.json2json.transformer.api.components.validation.ScalarTypeValidator
import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.JsonPath

/** This class is responsible only for validating additional transform operations. */
internal class AdditionalTransformValidator(
    private val operators: OperatorRegistry = OperatorRegistry.builtIn
) : MappingRule {

    override fun validate(mapping: PathMapping): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()
        val additionalTransform = mapping.additionalTransform ?: return errors

        val source = mapping.source
        val additionalSrc = additionalTransform.sourcePath
        val constantSrcValue = additionalTransform.constantSourceValue
        val operator = additionalTransform.operator

        // Validate additional source path syntax
        if (additionalSrc != null) {
            try {
                JsonPath.compile(additionalSrc)
            } catch (ex: RuntimeException) {
                errors.add(
                    ValidationError.of(ErrorCode.INVALID_JSON_PATH, additionalSrc, ex.message)
                )
            }
        }

        // Validate operator
        val resolved = validateOperator(operator, errors)

        // Validate constant value
        if (constantSrcValue != null && !ScalarTypeValidator.isScalar(constantSrcValue)) {
            errors.add(ValidationError.of(ErrorCode.INVALID_CONSTANT_NOT_SCALAR))
        }

        // Validate operator with source combinations
        errors.addAll(
            validateOperatorSourceCombinations(
                source,
                operator,
                resolved,
                additionalSrc,
                constantSrcValue,
            )
        )

        return errors
    }

    private fun validateOperator(
        operator: String?,
        errors: MutableList<ValidationError>,
    ): Operator? {
        if (operator == null) return null
        return operators[operator]
            ?: null.also { errors.add(ValidationError.of(ErrorCode.INVALID_OPERATOR, operator)) }
    }

    private fun validateOperatorSourceCombinations(
        source: String?,
        operator: String?,
        resolved: Operator?,
        additionalSrc: String?,
        constantSrcValue: Any?,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (additionalSrc != null && operator == null) {
            errors.add(ValidationError.of(ErrorCode.MISSING_OPERATOR, source, additionalSrc))
        }

        // Validate operator with null source
        if (source == null && operator != null) {
            errors.add(ValidationError.of(ErrorCode.INVALID_OPERATOR_WITH_SRC_NULL, operator))
        }

        // Validate unary operator rules
        if (source != null && resolved?.unary == true) {
            if (additionalSrc != null || constantSrcValue != null) {
                errors.add(
                    ValidationError.of(ErrorCode.INVALID_UNARY_OPERATOR, source, additionalSrc)
                )
            }
        }

        // Validate transform operand requirements
        errors.addAll(
            validateTransformOperands(additionalSrc, constantSrcValue, resolved, operator, source)
        )

        return errors
    }

    private fun validateTransformOperands(
        additionalSrc: String?,
        constantSrcValue: Any?,
        resolved: Operator?,
        operator: String?,
        source: String?,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (additionalSrc != null && constantSrcValue != null) {
            errors.add(
                ValidationError.of(
                    ErrorCode.INVALID_ADDITIONAL_TRANSFORM,
                    constantSrcValue,
                    additionalSrc,
                )
            )
        } else if (additionalSrc == null && constantSrcValue == null && resolved?.unary != true) {

            errors.add(ValidationError.of(ErrorCode.NULL_ADDITIONAL_TRANSFORM))

            if (source != null) {
                errors.add(
                    ValidationError.of(ErrorCode.MISSING_OPERAND_FOR_BINARY_OPERATOR, operator)
                )
            }
        }

        return errors
    }
}
