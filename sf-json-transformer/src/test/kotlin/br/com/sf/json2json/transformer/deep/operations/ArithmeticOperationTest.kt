package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.TransformationException
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.concretePaths
import br.com.sf.json2json.transformer.deep.support.indexesOf
import br.com.sf.json2json.transformer.deep.support.numbers
import java.math.BigDecimal
import java.math.MathContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows

@DisplayName("Arithmetic operations on values 5 levels deep")
class ArithmeticOperationTest : DeepTransformationTest() {

    private val balancePath = "$ACCOUNTS.balance"
    private val balances = source.numbers(balancePath)

    /** Decimal division as the engine does it: exact, or 16 significant digits if it never ends. */
    private fun decimalDivide(a: Double, b: Double): Double {
        val (x, y) = BigDecimal(a.toString()) to BigDecimal(b.toString())
        return runCatching { x.divide(y) }
            .getOrElse { x.divide(y, MathContext.DECIMAL64) }
            .toDouble()
    }

    @Test
    fun `applies ADD, MUL, SUB and DIV with constants to every balance`() {
        val b = balancePath
        val result =
            transform(
                PathMapping(b, "$.add[*]", additionalTransform = op("ADD", 10)),
                PathMapping(b, "$.mul[*]", additionalTransform = op("MUL", 2)),
                PathMapping(b, "$.rhsSub[*]", additionalTransform = op("RHS_SUB", 100)),
                PathMapping(b, "$.lhsSub[*]", additionalTransform = op("LHS_SUB", 100)),
                PathMapping(b, "$.rhsDiv[*]", additionalTransform = op("RHS_DIV", 10)),
                PathMapping(b, "$.lhsDiv[*]", additionalTransform = op("LHS_DIV", 3000.0)),
            )

        assertAll(
            { assertEquals(balances.map { it + 10 }, result.numbers("$.add")) },
            { assertEquals(balances.map { it * 2 }, result.numbers("$.mul")) },
            { assertEquals(balances.map { it - 100 }, result.numbers("$.rhsSub")) },
            { assertEquals(balances.map { 100 - it }, result.numbers("$.lhsSub")) },
            { assertEquals(balances.map { it / 10 }, result.numbers("$.rhsDiv")) },
            {
                assertEquals(balances.map { decimalDivide(3000.0, it) }, result.numbers("$.lhsDiv"))
            },
        )
    }

    @Test
    fun `adds a fee read from another path of the document to every balance`() {
        val feePath = "$.bank.regions[0].feeRate"
        val fee = (source.read<Any?>(feePath) as Number).toDouble()

        val result =
            transform(
                PathMapping(
                    balancePath,
                    "$.withFee[*]",
                    additionalTransform = op("ADD", sourcePath = feePath),
                ),
            )

        assertEquals(balances.map { it + fee }, result.numbers("$.withFee"))
    }

    @Test
    fun `multiplies every balance by the fee rate of its own region`() {
        val result =
            transform(
                PathMapping(
                    balancePath,
                    "$.r[*].c[*].ci[*].b[*].a[*].v",
                    additionalTransform = op("MUL", sourcePath = "$.bank.regions[*].feeRate"),
                ),
            )

        source.concretePaths(balancePath).forEach { path ->
            val (r, c, ci, b, a) = indexesOf(path)
            val fee = source.read<Number>("$.bank.regions[$r].feeRate").toDouble()
            val expected = source.read<Number>(path).toDouble() * fee
            val actual = result.read<Number>("$.r[$r].c[$c].ci[$ci].b[$b].a[$a].v").toDouble()
            assertEquals(expected, actual, path)
        }
    }

    @Test
    fun `rejects an arithmetic operation on a text value`() {
        assertThrows<TransformationException> {
            transform(PathMapping("$ACCOUNTS.id", "$.x[*]", additionalTransform = op("ADD", 1)))
        }
    }

    @Test
    fun `raises TransformationException on division by zero`() {
        assertThrows<TransformationException> {
            transform(PathMapping(balancePath, "$.x[*]", additionalTransform = op("RHS_DIV", 0)))
        }
    }
}
