package br.com.sf.json2json.transformer.api.components.transformation.operations

import java.time.Instant

/**
 * Epoch milliseconds to a UTC ISO-8601 instant (`2026-01-15T10:30:00Z`), the inverse of
 * [ToEpochMillisOperation]. Small epochs arrive as `Int`, so any whole number is accepted.
 */
internal class ToIso8601Operation : UnaryOperation {
    override fun execute(value: Any?): Any {
        require(value is Int || value is Long) {
            "Value must be a whole number (epoch milliseconds) for ISO8601 conversion"
        }
        return Instant.ofEpochMilli((value as Number).toLong()).toString()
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
