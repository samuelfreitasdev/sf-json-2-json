package br.com.sf.json2json.core.transformer.model

/**
 * A spec: the [pathMappings] to run in order, and the [lookupTables] they may use.
 *
 * [preProcessors] change the input before the mappings read it, and [postProcessors] change the
 * output after they write it, each in order.
 */
data class TransformationModel
@JvmOverloads
constructor(
    val lookupTables: List<LookupTable> = emptyList(),
    val pathMappings: List<PathMapping> = emptyList(),
    val preProcessors: List<ProcessorCall> = emptyList(),
    val postProcessors: List<ProcessorCall> = emptyList(),
)
