package br.com.sf.json2json.transformer.api.components.transformation.type

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Exact arithmetic on JSON numbers. Whole numbers stay whole and move to a wider type when the
 * result needs it (Int, Long, BigInteger); decimals are Double, or Float when an operand is a Float
 * and none is a Double, and become BigDecimal when the result leaves Double's range or an operand
 * is a big number.
 */
internal object Arithmetic {

    fun add(a: Number, b: Number): Number =
        combine(a, b, BigInteger::add, BigDecimal::add) { x, y -> x + y }

    fun subtract(a: Number, b: Number): Number =
        combine(a, b, BigInteger::subtract, BigDecimal::subtract) { x, y -> x - y }

    fun multiply(a: Number, b: Number): Number =
        combine(a, b, BigInteger::multiply, BigDecimal::multiply) { x, y -> x * y }

    /** Whole numbers stay whole only when the division is exact: 10 / 4 is 2.5, not 2. */
    fun divide(a: Number, b: Number): Number {
        if (isWhole(a) && isWhole(b)) {
            val (quotient, remainder) = whole(a).divideAndRemainder(whole(b))
            if (remainder.signum() == 0) return narrow(quotient, a, b)
        }
        return decimal(a, b, { x, y -> x.divide(y, MathContext.DECIMAL128) }) { x, y -> x / y }
    }

    fun isZero(n: Number): Boolean =
        when {
            isWhole(n) -> whole(n).signum() == 0
            n is BigDecimal -> n.signum() == 0
            else -> n.toDouble() == 0.0
        }

    private fun combine(
        a: Number,
        b: Number,
        onWhole: (BigInteger, BigInteger) -> BigInteger,
        onBig: (BigDecimal, BigDecimal) -> BigDecimal,
        onDouble: (Double, Double) -> Double,
    ): Number =
        if (isWhole(a) && isWhole(b)) narrow(onWhole(whole(a), whole(b)), a, b)
        else decimal(a, b, onBig, onDouble)

    private fun decimal(
        a: Number,
        b: Number,
        onBig: (BigDecimal, BigDecimal) -> BigDecimal,
        onDouble: (Double, Double) -> Double,
    ): Number {
        if (isBig(a) || isBig(b)) return onBig(big(a), big(b))
        val result = onDouble(a.toDouble(), b.toDouble())
        return when {
            result.isInfinite() -> onBig(big(a), big(b))
            a is Float && b !is Double || b is Float && a !is Double ->
                result.toFloat().takeUnless { it.isInfinite() } ?: result
            else -> result
        }
    }

    /** The narrowest type the result fits in, but never narrower than a Long operand. */
    private fun narrow(result: BigInteger, a: Number, b: Number): Number =
        when {
            result.bitLength() < Int.SIZE_BITS && !isLong(a) && !isLong(b) -> result.toInt()
            result.bitLength() < Long.SIZE_BITS -> result.toLong()
            else -> result
        }

    private fun isWhole(n: Number) =
        n is Int || n is Long || n is Short || n is Byte || n is BigInteger

    private fun isLong(n: Number) = n is Long || n is BigInteger

    private fun isBig(n: Number) = n is BigInteger || n is BigDecimal

    private fun whole(n: Number): BigInteger = n as? BigInteger ?: BigInteger.valueOf(n.toLong())

    private fun big(n: Number): BigDecimal =
        when (n) {
            is BigDecimal -> n
            is BigInteger -> BigDecimal(n)
            else -> if (isWhole(n)) BigDecimal.valueOf(n.toLong()) else BigDecimal(n.toString())
        }
}
