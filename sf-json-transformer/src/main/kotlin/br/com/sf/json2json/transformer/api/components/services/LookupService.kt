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
            return srcValues.map { value ->
                lookupTable.tableData.orEmpty().getOrDefault(value, value)
            }
        }

        return lookupTable.tableData.orEmpty().getOrDefault(srcValue, srcValue)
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
