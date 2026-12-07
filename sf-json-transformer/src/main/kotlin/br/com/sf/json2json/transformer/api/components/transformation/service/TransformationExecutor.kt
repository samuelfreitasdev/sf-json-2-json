package br.com.sf.json2json.transformer.api.components.transformation.service

import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.transformation.factory.OperationFactory
import br.com.sf.json2json.transformer.api.components.transformation.operations.UnaryOperation
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException

/** Service class responsible for executing transformations */
internal class TransformationExecutor {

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

        // Operations guard their inputs with require(...) (e.g. division by zero); surface those
        // failures as TransformationException like every other transformation error.
        return try {
            when {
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
        } catch (ex: IllegalArgumentException) {
            throw TransformationException("Operation $operation failed: ${ex.message}", ex)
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
