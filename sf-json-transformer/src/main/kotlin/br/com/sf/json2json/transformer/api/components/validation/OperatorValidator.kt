package br.com.sf.json2json.transformer.api.components.validation

import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException

/** Validates data types and operators for transformations. */
internal class OperatorValidator {

    fun validateOperatorAndTypes(
        srcValue: Any?,
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation?,
    ) {
        validateOperatorPresence(srcValue, additionalSourceValue, operator)
        validateUnaryOperator(srcValue, additionalSourceValue, operator)
        validateBinaryOperator(srcValue, additionalSourceValue, operator)
        validateTypeCompatibility(srcValue, additionalSourceValue, operator)
    }

    private fun validateOperatorPresence(
        srcValue: Any?,
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation?,
    ) {
        if (srcValue != null && additionalSourceValue != null && operator == null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.MISSING_OPERATOR,
                    srcValue,
                    additionalSourceValue,
                )
            )
        }
    }

    private fun validateUnaryOperator(
        srcValue: Any?,
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation?,
    ) {
        if (operator != null && SourceTransform.AllowedOperation.isUnary(operator)) {
            if (srcValue != null && additionalSourceValue != null) {
                throw TransformationException(
                    JsonPathTransformerValidationError.getStringFromBundle(
                        JsonPathTransformerValidationError.INVALID_UNARY_OPERATOR,
                        srcValue,
                        additionalSourceValue,
                    )
                )
            }
        }
    }

    private fun validateBinaryOperator(
        srcValue: Any?,
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation?,
    ) {
        if (
            operator != null &&
                !SourceTransform.AllowedOperation.isUnary(operator) &&
                anyOperandIsNull(srcValue, additionalSourceValue)
        ) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.INVALID_BINARY_OPERATOR,
                    operator,
                )
            )
        }
    }

    private fun validateTypeCompatibility(
        srcValue: Any?,
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation?,
    ) {
        if (operator == null) return

        validateSourceValueType(srcValue, operator)
        validateAdditionalSourceValueType(additionalSourceValue, operator)
    }

    private fun validateSourceValueType(
        srcValue: Any?,
        operator: SourceTransform.AllowedOperation,
    ) {
        when {
            srcValue is Number && !isValidNumericOperator(operator) -> {
                throwInvalidOperatorException(operator, "numeric")
            }
            srcValue is String && !isValidStringOperator(operator) -> {
                throwInvalidOperatorException(operator, "string")
            }
            srcValue is Boolean && !isValidBooleanOperator(operator) -> {
                throwInvalidOperatorException(operator, "boolean")
            }
        }
    }

    private fun validateAdditionalSourceValueType(
        additionalSourceValue: Any?,
        operator: SourceTransform.AllowedOperation,
    ) {
        when {
            additionalSourceValue is Number && SourceTransform.NUMERIC != operator.type -> {
                throwInvalidOperatorException(operator, "numeric")
            }
            additionalSourceValue is String && SourceTransform.STRING != operator.type -> {
                throwInvalidOperatorException(operator, "string")
            }
            additionalSourceValue is Boolean && SourceTransform.BOOLEAN != operator.type -> {
                throwInvalidOperatorException(operator, "boolean")
            }
        }
    }

    private fun isValidNumericOperator(operator: SourceTransform.AllowedOperation): Boolean {
        return SourceTransform.NUMERIC == operator.type ||
            SourceTransform.UNARY_TIME == operator.type
    }

    private fun isValidStringOperator(operator: SourceTransform.AllowedOperation): Boolean {
        return SourceTransform.STRING == operator.type ||
            SourceTransform.UNARY_TIME == operator.type
    }

    private fun isValidBooleanOperator(operator: SourceTransform.AllowedOperation): Boolean {
        return SourceTransform.BOOLEAN == operator.type ||
            SourceTransform.UNARY_BOOLEAN == operator.type
    }

    /** The message names the type [operator] works on, then the type of the value it got. */
    private fun throwInvalidOperatorException(
        operator: SourceTransform.AllowedOperation,
        foundType: String,
    ) {
        throw TransformationException(
            JsonPathTransformerValidationError.getStringFromBundle(
                JsonPathTransformerValidationError.INVALID_OPERATOR_FOR_TYPE,
                operator.name,
                expectedType(operator),
                foundType,
            )
        )
    }

    /** The value type in the words of the other messages, not the operator's internal kind. */
    private fun expectedType(operator: SourceTransform.AllowedOperation): String =
        when (operator.type) {
            SourceTransform.UNARY_BOOLEAN -> SourceTransform.BOOLEAN
            SourceTransform.UNARY_TIME -> "${SourceTransform.STRING} or ${SourceTransform.NUMERIC}"
            else -> operator.type
        }

    private fun anyOperandIsNull(srcValue: Any?, additionalSourceValue: Any?): Boolean {
        return srcValue == null || additionalSourceValue == null
    }
}
