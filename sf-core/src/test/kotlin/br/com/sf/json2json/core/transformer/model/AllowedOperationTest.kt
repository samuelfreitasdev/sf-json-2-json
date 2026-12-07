package br.com.sf.json2json.core.transformer.model

import br.com.sf.json2json.core.transformer.model.SourceTransform.AllowedOperation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class AllowedOperationTest {

    @Test
    fun `takes no operand only for the boolean negation and the date conversions`() {
        val unary = AllowedOperation.entries.filter { AllowedOperation.isUnary(it) }

        assertEquals(
            listOf(
                AllowedOperation.NOT,
                AllowedOperation.TO_EPOCHMILLIS,
                AllowedOperation.TO_ISO8601,
            ),
            unary,
        )
    }

    @Test
    fun `treats a missing operator as one that takes an operand`() {
        assertFalse(AllowedOperation.isUnary(null))
    }

    @Test
    fun `gives every operator one of the known value types`() {
        val known =
            setOf(
                SourceTransform.NUMERIC,
                SourceTransform.STRING,
                SourceTransform.BOOLEAN,
                SourceTransform.UNARY_BOOLEAN,
                SourceTransform.UNARY_TIME,
            )

        assertEquals(
            emptyList<AllowedOperation>(),
            AllowedOperation.entries.filter { it.type !in known },
        )
    }
}
