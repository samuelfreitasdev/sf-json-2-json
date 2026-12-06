package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.NullValuePolicy
import br.com.sf.json2json.transformer.api.components.transformation.TransformationsProvider
import br.com.sf.json2json.transformer.api.components.validation.JsonPathWildcardUtil.isArrayWildCard
import br.com.sf.json2json.transformer.api.components.validation.OperatorValidator
import br.com.sf.json2json.transformer.api.utils.JsonPathUtils.Companion.deeplySet
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath

/** Orchestrates the transformation process by coordinating various services. */
class TransformationExecutor(
    private val sourceValueExtractor: SourceValueExtractor,
    private val operatorValidator: OperatorValidator,
    private val lookupService: LookupService,
    private val pathManipulationService: PathManipulationService,
    private val nullValuePolicy: NullValuePolicy = NullValuePolicy.WRITE,
) {

    fun executeTransformation(
        pathMapping: PathMapping,
        inputObject: DocumentContext,
        configuration: Configuration,
        jsonContext: DocumentContext,
        model: TransformationModel,
    ): Map<String, Any?> {
        val sourceResult =
            sourceValueExtractor.extractSourceValue(pathMapping, jsonContext, configuration)
        var srcValue = sourceResult.value

        // A source that exists with an explicit null is written as null (unless the policy
        // omits it); lookups and operations are skipped for it.
        if (srcValue == null && sourceResult.isExplicitNull) {
            if (nullValuePolicy == NullValuePolicy.WRITE) {
                deeplySet(inputObject, JsonPath.compile(pathMapping.target), null)
            }
            return inputObject.json()
        }

        // Early return if the source path is missing and the value is not a constant
        if (srcValue == null && !sourceResult.isConstant) {
            return inputObject.json()
        }

        // Apply lookup transformation
        srcValue =
            lookupService.performLookup(
                srcValue,
                pathMapping.lookupTable,
                model.lookupTables,
                configuration,
            )

        // Process additional transformations
        srcValue =
            processAdditionalTransformations(
                srcValue,
                pathMapping,
                jsonContext,
                sourceResult.isConstant,
            )

        // Set the transformed value in the target path
        setTargetValue(pathMapping, srcValue, inputObject, configuration)

        return inputObject.json()
    }

    private fun processAdditionalTransformations(
        srcValue: Any?,
        pathMapping: PathMapping,
        jsonContext: DocumentContext,
        srcValueIsConstant: Boolean,
    ): Any? {
        if (srcValueIsConstant || pathMapping.additionalTransform == null) {
            return srcValue
        }

        val additionalSourceValue =
            sourceValueExtractor.extractAdditionalSourceValue(
                pathMapping.additionalTransform,
                jsonContext,
            )

        val operator = pathMapping.additionalTransform?.operator
        val operatorEnum = operator?.let { SourceTransform.AllowedOperation.valueOf(it) }

        if (
            additionalSourceValue != null || SourceTransform.AllowedOperation.isUnary(operatorEnum)
        ) {
            operatorValidator.validateOperatorAndTypes(
                srcValue,
                additionalSourceValue,
                operatorEnum,
            )
            if (operatorEnum != null) {
                return TransformationsProvider.apply(srcValue, additionalSourceValue, operatorEnum)
            }
        }

        return srcValue
    }

    private fun setTargetValue(
        pathMapping: PathMapping,
        srcValue: Any?,
        inputObject: DocumentContext,
        configuration: Configuration,
    ) {
        val target = pathMapping.target

        if (configuration.jsonProvider().isArray(srcValue) && isArrayWildCard(target, false)) {
            setArrayValues(srcValue, target, inputObject, configuration)
        } else {
            deeplySet(inputObject, JsonPath.compile(target), srcValue)
        }
    }

    private fun setArrayValues(
        srcValue: Any?,
        target: String,
        inputObject: DocumentContext,
        configuration: Configuration,
    ) {
        val arrayLength = configuration.jsonProvider().length(srcValue)
        for (i in 0 until arrayLength) {
            val updatedPath = pathManipulationService.replaceWildCardWith(target, i)
            val arrayValue = configuration.jsonProvider().getArrayIndex(srcValue, i)
            deeplySet(inputObject, JsonPath.compile(updatedPath), arrayValue)
        }
    }
}
