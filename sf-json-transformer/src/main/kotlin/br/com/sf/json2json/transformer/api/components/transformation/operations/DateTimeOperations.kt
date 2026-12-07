package br.com.sf.json2json.transformer.api.components.transformation.operations

import java.text.SimpleDateFormat
import java.time.Instant
import java.util.*

/** Date and time conversion operations */
internal class ToIso8601Operation : UnaryOperation {
    override fun execute(value: Any?): Any {
        require(value is Long) {
            "Value must be a Long (epoch milliseconds) for ISO8601 conversion"
        }
        return epochMillisToIso8601(value)
    }

    private fun epochMillisToIso8601(epochMillis: Long): String {
        val format = "yyyy-MM-dd HH:mm:ss z"
        val sdf = SimpleDateFormat(format, Locale.getDefault())
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(epochMillis))
    }
}

internal class ToEpochMillisOperation : UnaryOperation {
    override fun execute(value: Any?): Any {
        require(value is String) {
            "Value must be a String (ISO8601 format) for epoch milliseconds conversion"
        }
        return iso8601ToEpochMillis(value)
    }

    private fun iso8601ToEpochMillis(time: String): Long {
        val strToDate = Instant.parse(time)
        return strToDate.toEpochMilli()
    }
}
