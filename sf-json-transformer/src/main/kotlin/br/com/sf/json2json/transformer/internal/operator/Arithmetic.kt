package br.com.sf.json2json.transformer.internal.operator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Exact arithmetic on JSON numbers. Whole numbers stay whole and move to a wider type when the
 * result needs it (Int, Long, BigInteger). Decimals are computed as the decimal numbers they are
 * written as (`0.1`, not its binary approximation), so `24 × 0.1` is `2.4`. The result is a Double
 * (or a Float, when an operand is a Float and none is a Double) when that holds it exactly, and a
 * BigDecimal otherwise or when an operand is a big number. A division that does not terminate is
 * rounded to 16 significant digits, or 34 when an operand is a big number.
 */
internal object Arithmetic {

    fun add(a: Number, b: Number): Number = combine(a, b, BigInteger::add, BigDecimal::add)

    fun subtract(a: Number, b: Number): Number =
        combine(a, b, BigInteger::subtract, BigDecimal::subtract)

    fun multiply(a: Number, b: Number): Number =
        combine(a, b, BigInteger::multiply, BigDecimal::multiply)

    /** Whole numbers stay whole only when the division is exact: 10 / 4 is 2.5, not 2. */
    fun divide(a: Number, b: Number): Number {
        if (isWhole(a) && isWhole(b)) {
            val (quotient, remainder) = whole(a).divideAndRemainder(whole(b))
            if (remainder.signum() == 0) return narrow(quotient, a, b)
        }
        val rounding = if (isBig(a) || isBig(b)) MathContext.DECIMAL128 else MathContext.DECIMAL64
        return decimal(a, b) { x, y ->
            runCatching { x.divide(y) }.getOrElse { x.divide(y, rounding) }
        }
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
        onDecimal: (BigDecimal, BigDecimal) -> BigDecimal,
    ): Number =
        if (isWhole(a) && isWhole(b)) narrow(onWhole(whole(a), whole(b)), a, b)
        else decimal(a, b, onDecimal)

    private fun decimal(
        a: Number,
        b: Number,
        operation: (BigDecimal, BigDecimal) -> BigDecimal,
    ): Number {
        val result = operation(big(a), big(b))
        if (isBig(a) || isBig(b)) return result
        val asFloat = a is Float && b !is Double || b is Float && a !is Double
        if (asFloat)
            result
                .toFloat()
                .takeIf { holds(it, result) }
                ?.let {
                    return it
                }
        return result.toDouble().takeIf { holds(it, result) } ?: result
    }

    /** Whether [n] is [exact], as written: `2.4`, but not `2.4000000000000004` for `2.4`. */
    private fun holds(n: Number, exact: BigDecimal): Boolean =
        n.toDouble().isFinite() && BigDecimal(n.toString()).compareTo(exact) == 0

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
