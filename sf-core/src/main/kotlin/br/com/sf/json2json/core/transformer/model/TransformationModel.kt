package br.com.sf.json2json.core.transformer.model

data class TransformationModel(
    val lookupTables: List<LookupTable> = emptyList(),
    val pathMappings: List<PathMapping> = emptyList(),
) {
    override fun toString(): String {
        return "TransformationModel [lookupTables = $lookupTables, pathMappings = $pathMappings]"
    }
}
