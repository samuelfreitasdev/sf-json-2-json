package br.com.sf.json2json.transformer.api.components.transformation.factory

import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.transformation.operations.AddOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.AndOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.ConcatenateOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.DivideOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.MultiplyOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.NotOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.Operation
import br.com.sf.json2json.transformer.api.components.transformation.operations.OrOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.SubtractOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.ToEpochMillisOperation
import br.com.sf.json2json.transformer.api.components.transformation.operations.ToIso8601Operation
import br.com.sf.json2json.transformer.api.components.transformation.operations.XorOperation
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException

/** Factory class for creating transformation operations based on the operation type */
internal object OperationFactory {

    private val operations =
        mapOf(
            SourceTransform.AllowedOperation.ADD to AddOperation(),
            SourceTransform.AllowedOperation.LHS_SUB to SubtractOperation(),
            SourceTransform.AllowedOperation.RHS_SUB to SubtractOperation(),
            SourceTransform.AllowedOperation.MUL to MultiplyOperation(),
            SourceTransform.AllowedOperation.LHS_DIV to DivideOperation(),
            SourceTransform.AllowedOperation.RHS_DIV to DivideOperation(),
            SourceTransform.AllowedOperation.LHS_STRING_CONCAT to ConcatenateOperation(),
            SourceTransform.AllowedOperation.RHS_STRING_CONCAT to ConcatenateOperation(),
            SourceTransform.AllowedOperation.AND to AndOperation(),
            SourceTransform.AllowedOperation.OR to OrOperation(),
            SourceTransform.AllowedOperation.XOR to XorOperation(),
            SourceTransform.AllowedOperation.NOT to NotOperation(),
            SourceTransform.AllowedOperation.TO_ISO8601 to ToIso8601Operation(),
            SourceTransform.AllowedOperation.TO_EPOCHMILLIS to ToEpochMillisOperation(),
        )

    /** Creates an operation instance based on the allowed operation type */
    fun createOperation(operation: SourceTransform.AllowedOperation): Operation {
        return operations[operation]
            ?: throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.UNSUPPORTED_OPERATION,
                    operation.name,
                )
            )
    }
}
