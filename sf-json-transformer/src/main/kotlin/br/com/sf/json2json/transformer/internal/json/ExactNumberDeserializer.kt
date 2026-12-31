package br.com.sf.json2json.transformer.internal.json

import java.math.BigDecimal
import kotlin.math.abs
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.deser.std.StdScalarDeserializer

/**
 * Reads an untyped JSON number without losing digits. A decimal is a `Double`, unless a `Double`
 * would change it: then it is a `BigDecimal`. Whole numbers are `Int`, `Long` or `BigInteger`.
 */
internal class ExactNumberDeserializer : StdScalarDeserializer<Number>(Number::class.java) {

    override fun deserialize(parser: JsonParser, context: DeserializationContext): Number {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_FLOAT)) return parser.numberValue
        // A short number in the normal range always survives the trip through a Double, so the
        // costly comparison is only for the rest.
        if (parser.stringLength <= SAFE_LENGTH) {
            val value = parser.doubleValue
            if (value.isFinite() && abs(value) >= java.lang.Double.MIN_NORMAL) return value
        }
        val exact = parser.decimalValue
        val rounded = exact.toDouble()
        val holds = rounded.isFinite() && BigDecimal.valueOf(rounded).compareTo(exact) == 0
        return if (holds) rounded else exact
    }

    private companion object {
        /** A `Double` holds any 15 significant digits. */
        const val SAFE_LENGTH = 15
    }
}
