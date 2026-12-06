package br.com.sf.json2json.transformer.api.components.transformation.service

import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.transformation.factory.OperationFactory
import br.com.sf.json2json.transformer.api.components.transformation.operations.UnaryOperation
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException

/** Service class responsible for executing transformations */
class TransformationExecutor {

    /** Executes the transformation operation with proper parameter ordering */
    fun executeTransformation(
        srcValue: Any?,
        srcPostProcessingVal: Any?,
        operation: SourceTransform.AllowedOperation?,
    ): Any? {
        if (operation == null) {
            throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.UNSUPPORTED_OPERATION,
                    "null",
                )
            )
        }

        val operationInstance = OperationFactory.createOperation(operation)

        return when {
            operationInstance is UnaryOperation -> {
                operationInstance.execute(srcValue)
            }
            isLeftHandSideOperation(operation) -> {
                operationInstance.execute(srcPostProcessingVal, srcValue)
            }
            else -> {
                operationInstance.execute(srcValue, srcPostProcessingVal)
            }
        }
    }

    private fun isLeftHandSideOperation(operation: SourceTransform.AllowedOperation): Boolean {
        return operation in
            setOf(
                SourceTransform.AllowedOperation.LHS_SUB,
                SourceTransform.AllowedOperation.LHS_DIV,
                SourceTransform.AllowedOperation.LHS_STRING_CONCAT,
            )
    }
}
