package br.com.sf.json2json.transformer.deep.integration

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import java.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively

@Tag("slow")
@DisplayName("Performance on large 5-level trees")
class LargeTreePerformanceTest : DeepTransformationTest() {

    @Test
    fun `transforms 10 thousand accounts 5 levels deep in under 10 seconds`() {
        val generated = mapper.writeValueAsString(bank(regions = 5, fanOut = 5, accounts = 16))

        val result =
            assertTimeoutPreemptively(Duration.ofSeconds(10)) {
                transform(PathMapping("$ACCOUNTS.id", "$.a[*].id"), input = generated)
            }

        assertEquals(5 * 5 * 5 * 5 * 16, result.read<List<Any?>>("$.a").size)
    }

    /** A regular tree: [regions] × [fanOut] countries × [fanOut] cities × [fanOut] branches. */
    private fun bank(regions: Int, fanOut: Int, accounts: Int): Map<String, Any?> {
        var n = 0
        fun <T> level(size: Int, child: () -> T) = List(size) { child() }
        val tree =
            level(regions) {
                mapOf(
                    "countries" to
                        level(fanOut) {
                            mapOf(
                                "cities" to
                                    level(fanOut) {
                                        mapOf(
                                            "branches" to
                                                level(fanOut) {
                                                    mapOf(
                                                        "accounts" to
                                                            level(accounts) {
                                                                mapOf("id" to "acc-${n++}")
                                                            },
                                                    )
                                                },
                                        )
                                    },
                            )
                        },
                )
            }
        return mapOf("bank" to mapOf("regions" to tree))
    }
}
