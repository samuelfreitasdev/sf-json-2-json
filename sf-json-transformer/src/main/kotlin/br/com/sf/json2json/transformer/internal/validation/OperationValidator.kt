package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil
import com.jayway.jsonpath.JsonPath

/**
 * Checks a mapping's `operation` or `operations`, which are exclusive: a known operator on a
 * source, the operand it needs (one, or none for a unary operator), a valid operand path and a
 * scalar operand. One error per problem.
 */
internal class OperationValidator(private val operators: OperatorRegistry) : MappingRule {

    override fun validate(mapping: Mapping): List<ValidationError> = buildList {
        if (mapping.operation != null && mapping.operations != null)
            add(ValidationError.of(ErrorCode.AMBIGUOUS_OPERATION))
        listOfNotNull(mapping.operation).plus(mapping.operations.orEmpty()).forEach {
            addAll(validate(it, mapping))
        }
    }

    private fun validate(operation: Operation, mapping: Mapping): List<ValidationError> {
        val name = operation.operator
        val path = operation.operandPath
        val constant = operation.operand
        val operator = operators[name]
        val hasOperand = path != null || constant != null

        return buildList {
            if (path != null)
                invalidPath(path)?.let(::add) ?: moreWildcards(path, mapping)?.let(::add)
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

    /** The operand is read at the source's indexes, so it cannot have more wildcards. */
    private fun moreWildcards(path: String, mapping: Mapping): ValidationError? {
        val source = mapping.source ?: return null
        val operandWildcards = JsonPathWildcardUtil.count(path)
        val sourceWildcards = JsonPathWildcardUtil.count(source)
        return if (operandWildcards > sourceWildcards)
            ValidationError.of(
                ErrorCode.OPERAND_HAS_MORE_WILDCARDS,
                path,
                operandWildcards,
                source,
                sourceWildcards,
            )
        else null
    }

    private fun invalidPath(path: String): ValidationError? =
        try {
            JsonPath.compile(path)
            null
        } catch (ex: RuntimeException) {
            ValidationError.of(ErrorCode.INVALID_PATH, path, ex.message)
        }
}
