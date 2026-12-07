package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TracedWrite
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.NullValuePolicy
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.path.JsonPathUtils.Companion.deeplySet
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil.isArrayWildCard
import br.com.sf.json2json.transformer.internal.path.PathManipulationService
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath

/** Orchestrates the transformation process by coordinating various services. */
internal class TransformationExecutor(
    private val sourceValueExtractor: SourceValueExtractor,
    private val lookupService: LookupService,
    private val pathManipulationService: PathManipulationService,
    private val nullValuePolicy: NullValuePolicy = NullValuePolicy.WRITE,
    private val sourcePathTracer: SourcePathTracer = SourcePathTracer(),
    private val operators: OperatorRegistry = OperatorRegistry.builtIn,
) {

    fun executeTransformation(
        pathMapping: PathMapping,
        inputObject: DocumentContext,
        configuration: Configuration,
        jsonContext: DocumentContext,
        model: TransformationModel,
        writes: MutableList<TracedWrite>? = null,
    ) {
        val trace = writes?.let { WriteTrace(it, pathMapping, jsonContext) }
        val sourceResult =
            sourceValueExtractor.extractSourceValue(pathMapping, jsonContext, configuration)
        var srcValue = sourceResult.value

        // A source that exists with an explicit null is written as null (unless the policy
        // omits it); lookups and operations are skipped for it.
        if (srcValue == null && sourceResult.isExplicitNull) {
            if (nullValuePolicy == NullValuePolicy.WRITE) {
                deeplySet(inputObject, JsonPath.compile(pathMapping.target), null)
                trace?.wrote(pathMapping.target)
            }
            return
        }

        // Early return if the source path is missing and the value is not a constant
        if (srcValue == null && !sourceResult.isConstant) {
            return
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

        // A binary operation without its operand is skipped, like a mapping without its source
        if (srcValue === MISSING_OPERAND) return

        // Set the transformed value in the target path
        setTargetValue(pathMapping, srcValue, inputObject, configuration, trace)
    }

    /**
     * Writes the constant of [pathMapping] into every element its wildcard target matches in
     * [output], the document the other mappings built; nothing when there is no such element.
     */
    fun fillList(
        pathMapping: PathMapping,
        output: DocumentContext,
        writes: MutableList<TracedWrite>? = null,
    ) {
        val trace = writes?.let { WriteTrace(it, pathMapping, output) }
        val value = pathMapping.additionalTransform?.constantSourceValue
        for (target in pathManipulationService.elementPaths(pathMapping.target, output)) {
            deeplySet(output, JsonPath.compile(target), value)
            trace?.wrote(target)
        }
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

        // The spec validation already rejected unknown operators.
        val operator = pathMapping.additionalTransform?.operator?.let { operators[it] }
        if (operator == null) return srcValue
        if (additionalSourceValue == null && !operator.unary) return MISSING_OPERAND

        // A list (from a deep scan, a filter or a list value) is operated on element by element,
        // as a lookup translates it.
        fun apply(value: Any?) = operator.apply(value, additionalSourceValue)
        return if (srcValue is List<*>) srcValue.map(::apply) else apply(srcValue)
    }

    private fun setTargetValue(
        pathMapping: PathMapping,
        srcValue: Any?,
        inputObject: DocumentContext,
        configuration: Configuration,
        trace: WriteTrace?,
    ) {
        val target = pathMapping.target

        if (configuration.jsonProvider().isArray(srcValue) && isArrayWildCard(target, false)) {
            setArrayValues(srcValue, target, inputObject, configuration, trace)
        } else {
            deeplySet(inputObject, JsonPath.compile(target), srcValue)
            trace?.wrote(target)
        }
    }

    private fun setArrayValues(
        srcValue: Any?,
        target: String,
        inputObject: DocumentContext,
        configuration: Configuration,
        trace: WriteTrace?,
    ) {
        val arrayLength = configuration.jsonProvider().length(srcValue)
        for (i in 0 until arrayLength) {
            val updatedPath = pathManipulationService.replaceWildCardWith(target, i)
            val arrayValue = configuration.jsonProvider().getArrayIndex(srcValue, i)
            deeplySet(inputObject, JsonPath.compile(updatedPath), arrayValue)
            trace?.wroteElement(updatedPath, i, arrayLength)
        }
    }

    private companion object {
        /** What [processAdditionalTransformations] returns when the operand is missing. */
        val MISSING_OPERAND = Any()
    }

    /** Records each value written for one mapping, with the input paths it came from. */
    private inner class WriteTrace(
        private val writes: MutableList<TracedWrite>,
        pathMapping: PathMapping,
        jsonContext: DocumentContext,
    ) {
        private val sources = sourcePathTracer.paths(pathMapping.source, jsonContext)
        private val operands =
            sourcePathTracer.paths(pathMapping.additionalTransform?.sourcePath, jsonContext)

        fun wrote(target: String) {
            writes += TracedWrite(sources, sourcePathTracer.normalize(target), operands)
        }

        /** Element [index] of a list source, written to its own place in a wildcard target. */
        fun wroteElement(target: String, index: Int, length: Int) {
            val source =
                when (sources.size) {
                    length -> listOf(sources[index])
                    1 -> listOf("${sources.single()}[$index]") // a whole list read at one path
                    else -> emptyList()
                }
            writes += TracedWrite(source, sourcePathTracer.normalize(target), operands)
        }
    }
}
