package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.transformer.ErrorCode
import com.jayway.jsonpath.Configuration

/** Handles lookup operations for transformation values. */
internal class LookupService {

    fun performLookup(
        srcValue: Any?,
        lookupName: String?,
        lookups: Map<String, Map<String, Any?>?>,
        configuration: Configuration,
    ): Any? {
        if (lookupName == null) {
            return srcValue
        }

        val table = lookups[lookupName] ?: throw ErrorCode.UNKNOWN_LOOKUP.failure(lookupName)

        if (configuration.jsonProvider().isArray(srcValue)) {
            val srcValues = srcValue as List<Any?>
            return srcValues.map { value -> translate(value, table) }
        }

        return translate(srcValue, table)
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
}
