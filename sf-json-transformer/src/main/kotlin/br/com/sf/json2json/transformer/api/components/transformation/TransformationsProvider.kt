package br.com.sf.json2json.transformer.api.components.transformation

import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.components.transformation.service.TransformationExecutor

/** Main provider class for transformations operations. */
internal object TransformationsProvider {

    private val transformationExecutor = TransformationExecutor()

    /**
     * Applies the specified transformation operation to the given values
     *
     * @param srcValue The primary source value
     * @param srcPostProcessingVal The secondary value for binary operations
     * @param op The operation to perform
     * @return The result of the transformation
     */
    fun apply(
        srcValue: Any?,
        srcPostProcessingVal: Any?,
        op: SourceTransform.AllowedOperation?,
    ): Any? {
        return transformationExecutor.executeTransformation(srcValue, srcPostProcessingVal, op)
    }
}
