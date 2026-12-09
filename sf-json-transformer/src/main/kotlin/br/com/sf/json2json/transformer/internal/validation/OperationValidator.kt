package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import com.jayway.jsonpath.JsonPath

/**
 * Checks a mapping's `operation`: a known operator on a source, the operand it needs (one, or none
 * for a unary operator), a valid operand path and a scalar operand. One error per problem.
 */
internal class OperationValidator(private val operators: OperatorRegistry) : MappingRule {

    override fun validate(mapping: PathMapping): List<ValidationError> {
        val operation = mapping.operation ?: return emptyList()
        val name = operation.operator
        val path = operation.operandPath
        val constant = operation.operand
        val operator = operators[name]
        val hasOperand = path != null || constant != null

        return buildList {
            if (path != null) invalidPath(path)?.let(::add)
            if (constant != null && !ScalarTypeValidator.isScalar(constant))
                add(ValidationError.of(ErrorCode.CONSTANT_NOT_SCALAR))
            if (path != null && constant != null)
                add(ValidationError.of(ErrorCode.AMBIGUOUS_OPERAND, constant, path))

            when {
                operator == null -> add(ValidationError.of(ErrorCode.UNKNOWN_OPERATOR, name))
                mapping.source == null ->
                    add(ValidationError.of(ErrorCode.OPERATOR_WITHOUT_SOURCE, name))
                operator.unary && hasOperand ->
                    add(ValidationError.of(ErrorCode.UNARY_OPERATOR_WITH_OPERAND, name))
                !operator.unary && !hasOperand ->
                    add(ValidationError.of(ErrorCode.MISSING_OPERAND, name))
            }
        }
    }

    private fun invalidPath(path: String): ValidationError? =
        try {
            JsonPath.compile(path)
            null
        } catch (ex: RuntimeException) {
            ValidationError.of(ErrorCode.INVALID_PATH, path, ex.message)
        }
}
