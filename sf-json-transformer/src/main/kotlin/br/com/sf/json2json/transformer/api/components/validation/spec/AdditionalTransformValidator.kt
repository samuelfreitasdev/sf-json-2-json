package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.api.components.transformation.operator.OperatorRegistry
import br.com.sf.json2json.transformer.api.components.validation.ScalarTypeValidator
import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.JsonPath

/**
 * Checks a mapping's `additionalTransform`: a known operator, the operand it needs (one, or none
 * for a unary operator), a valid operand path and a scalar constant. One error per problem.
 */
internal class AdditionalTransformValidator(
    private val operators: OperatorRegistry = OperatorRegistry.builtIn
) : MappingRule {

    override fun validate(mapping: PathMapping): List<ValidationError> {
        val transform = mapping.additionalTransform ?: return emptyList()
        val source = mapping.source
        val path = transform.sourcePath
        val constant = transform.constantSourceValue
        val name = transform.operator
        val operator = name?.let { operators[it] }
        val hasOperand = path != null || constant != null

        return buildList {
            if (path != null) invalidPath(path)?.let(::add)
            if (constant != null && !ScalarTypeValidator.isScalar(constant))
                add(ValidationError.of(ErrorCode.CONSTANT_NOT_SCALAR))
            if (path != null && constant != null)
                add(ValidationError.of(ErrorCode.AMBIGUOUS_OPERAND, constant, path))

            when {
                name == null && !hasOperand ->
                    add(ValidationError.of(ErrorCode.EMPTY_ADDITIONAL_TRANSFORM, mapping.target))
                name == null && path != null ->
                    add(ValidationError.of(ErrorCode.OPERAND_WITHOUT_OPERATOR, source, path))
                name == null -> {} // a constant without an operator
                operator == null -> add(ValidationError.of(ErrorCode.UNKNOWN_OPERATOR, name))
                source == null -> add(ValidationError.of(ErrorCode.OPERATOR_WITHOUT_SOURCE, name))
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
