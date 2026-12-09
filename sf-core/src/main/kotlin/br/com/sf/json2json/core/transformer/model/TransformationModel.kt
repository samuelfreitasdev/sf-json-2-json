package br.com.sf.json2json.core.transformer.model

/** A spec: the [pathMappings] to run in order, and the [lookupTables] they may use. */
data class TransformationModel
@JvmOverloads
constructor(
    val lookupTables: List<LookupTable> = emptyList(),
    val pathMappings: List<PathMapping> = emptyList(),
)
