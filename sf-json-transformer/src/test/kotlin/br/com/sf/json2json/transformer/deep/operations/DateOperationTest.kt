package br.com.sf.json2json.transformer.deep.operations

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.list
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Date operations on values 5 levels deep")
class DateOperationTest : DeepTransformationTest() {

    @Test
    fun `converts every openedAt date to epoch milliseconds`() {
        val result =
            transform(
                PathMapping(
                    "$ACCOUNTS.openedAt",
                    "$.epochs[*]",
                    operation = op("TO_EPOCH_MILLIS"),
                ),
            )

        val expected =
            source.list("$ACCOUNTS.openedAt").map { Instant.parse(it as String).toEpochMilli() }
        assertEquals(expected, result.list("$.epochs").map { (it as Number).toLong() })
    }

    @Test
    fun `converts every openedAt epoch back to the same ISO-8601 instant`() {
        val epochs =
            transform(
                PathMapping(
                    "$ACCOUNTS.openedAt",
                    "$.epochs[*]",
                    operation = op("TO_EPOCH_MILLIS"),
                ),
            )
        val result =
            transform(
                PathMapping("$.epochs[*]", "$.dates[*]", operation = op("TO_ISO_8601")),
                input = epochs.jsonString(),
            )

        val expected =
            source.list("$ACCOUNTS.openedAt").map { Instant.parse(it as String).toString() }
        assertEquals(expected, result.list("$.dates"))
    }
}
