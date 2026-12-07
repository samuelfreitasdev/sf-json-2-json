package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import com.jayway.jsonpath.Configuration

/** Handles lookup operations for transformation values. */
internal class LookupService {

    fun performLookup(
        srcValue: Any?,
        tableName: String?,
        lookupTables: List<LookupTable>,
        configuration: Configuration,
    ): Any? {
        if (tableName == null) {
            return srcValue
        }

        val lookupTable = findLookupTable(tableName, lookupTables)

        if (configuration.jsonProvider().isArray(srcValue)) {
            val srcValues = srcValue as List<Any?>
            return srcValues.map { value -> translate(value, lookupTable.tableData) }
        }

        return translate(srcValue, lookupTable.tableData)
    }

    /**
     * Keys are text, so a number or a boolean is looked up by its text (`1` → `"1"`); objects,
     * lists and `null` are kept as they are.
     */
    private fun translate(value: Any?, table: Map<String, Any?>): Any? {
        val key =
            when (value) {
                is String,
                is Number,
                is Boolean -> value.toString()
                else -> return value
            }
        return if (key in table) table[key] else value
    }

    private fun findLookupTable(tableName: String, lookupTables: List<LookupTable>): LookupTable {
        return lookupTables.find { it.tableName == tableName }
            ?: throw TransformationException(
                JsonPathTransformerValidationError.getStringFromBundle(
                    JsonPathTransformerValidationError.INVALID_LOOKUP_TABLE_REF,
                    tableName,
                )
            )
    }
}
