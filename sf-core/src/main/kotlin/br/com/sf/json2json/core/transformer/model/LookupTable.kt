package br.com.sf.json2json.core.transformer.model

data class LookupTable(
    val tableData: TableData,
    val tableName: String,
) {
    override fun toString(): String {
        return "LookupTable [tableData = $tableData, tableName = $tableName]"
    }
}
