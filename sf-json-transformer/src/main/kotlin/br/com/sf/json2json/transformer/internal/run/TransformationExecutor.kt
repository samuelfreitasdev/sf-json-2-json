package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedWrite
import br.com.sf.json2json.transformer.NullValuePolicy
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.path.JsonPathUtils.Companion.deeplySet
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil.isArrayWildCard
import br.com.sf.json2json.transformer.internal.path.PathManipulationService
import br.com.sf.json2json.transformer.internal.path.PreparedMapping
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
        mapping: Mapping,
        inputObject: DocumentContext,
        configuration: Configuration,
        jsonContext: DocumentContext,
        model: MappingSpec,
        writes: MutableList<TracedWrite>? = null,
    ) =
        executeTransformation(
            PreparedMapping(mapping),
            inputObject,
            configuration,
            jsonContext,
            model,
            writes,
        )

    /** Applies [prepared], using the source value and the target segments it already has. */
    fun executeTransformation(
        prepared: PreparedMapping,
        inputObject: DocumentContext,
        configuration: Configuration,
        jsonContext: DocumentContext,
        model: MappingSpec,
        writes: MutableList<TracedWrite>? = null,
    ) {
        val mapping = prepared.mapping
        val trace = writes?.let { WriteTrace(it, mapping, jsonContext) }
        val sourceResult =
            prepared.value?.let {
                sourceValueExtractor.element(it, mapping.source!!, configuration)
            } ?: sourceValueExtractor.extractSourceValue(mapping, jsonContext, configuration)
        var srcValue = sourceResult.value

        // A source that exists with an explicit null is written as null (unless the policy
        // omits it); lookups and operations are skipped for it.
        if (srcValue == null && sourceResult.isExplicitNull) {
            if (nullValuePolicy == NullValuePolicy.WRITE) {
                write(prepared, null, inputObject)
                trace?.wrote(mapping.target)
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
                mapping.lookup,
                model.lookups,
                configuration,
            )

        srcValue =
            applyOperation(
                srcValue,
                mapping,
                jsonContext,
                sourceResult.isConstant,
                prepared.operand,
            )

        // A binary operation without its operand is skipped, like a mapping without its source
        if (srcValue === MISSING_OPERAND) return

        // Set the transformed value in the target path
        setTargetValue(prepared, srcValue, inputObject, configuration, trace)
    }

    /**
     * Writes the constant of [mapping] into every element its wildcard target matches in [output],
     * the document the other mappings built; nothing when there is no such element.
     */
    fun fillList(
        mapping: Mapping,
        output: DocumentContext,
        writes: MutableList<TracedWrite>? = null,
    ) {
        val trace = writes?.let { WriteTrace(it, mapping, output) }
        val value = mapping.constant
        for (target in pathManipulationService.elementPaths(mapping.target, output)) {
            deeplySet(output, JsonPath.compile(target), value)
            trace?.wrote(target)
        }
    }

    private fun applyOperation(
        srcValue: Any?,
        mapping: Mapping,
        jsonContext: DocumentContext,
        srcValueIsConstant: Boolean,
        prepared: Lazy<Any?>?,
    ): Any? {
        val operation = mapping.operation
        if (srcValueIsConstant || operation == null) return srcValue

        // The spec validation already rejected unknown operators.
        val operator = operators[operation.operator] ?: return srcValue
        val operand =
            if (prepared != null) prepared.value
            else sourceValueExtractor.extractOperand(operation, jsonContext)
        if (operand == null && !operator.unary) return MISSING_OPERAND

        // A list (from a deep scan, a filter or a list value) is operated on element by element,
        // as a lookup translates it.
        fun apply(value: Any?) = operator.apply(value, operand)
        return if (srcValue is List<*>) srcValue.map(::apply) else apply(srcValue)
    }

    private fun setTargetValue(
        prepared: PreparedMapping,
        srcValue: Any?,
        inputObject: DocumentContext,
        configuration: Configuration,
        trace: WriteTrace?,
    ) {
        val target = prepared.mapping.target

        // A target already split has no wildcard left.
        if (
            prepared.target == null &&
                configuration.jsonProvider().isArray(srcValue) &&
                isArrayWildCard(target)
        ) {
            setArrayValues(srcValue, target, inputObject, configuration, trace)
        } else {
            write(prepared, srcValue, inputObject)
            trace?.wrote(target)
        }
    }

    /** Writes [value] at the target of [prepared], split already or compiled now. */
    private fun write(prepared: PreparedMapping, value: Any?, output: DocumentContext) {
        if (prepared.target != null) deeplySet(output, prepared.target, value)
        else deeplySet(output, JsonPath.compile(prepared.mapping.target), value)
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
        /** What [applyOperation] returns when the operand is missing. */
        val MISSING_OPERAND = Any()
    }

    /** Records each value written for one mapping, with the input paths it came from. */
    private inner class WriteTrace(
        private val writes: MutableList<TracedWrite>,
        mapping: Mapping,
        jsonContext: DocumentContext,
    ) {
        private val sources = sourcePathTracer.paths(mapping.source, jsonContext)
        private val operands = sourcePathTracer.paths(mapping.operation?.operandPath, jsonContext)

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
