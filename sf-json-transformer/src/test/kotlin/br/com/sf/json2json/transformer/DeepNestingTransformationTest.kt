package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TableData
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import com.fasterxml.jackson.module.kotlin.readValue
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import java.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertTimeoutPreemptively

/**
 * Transformation scenarios with at least 5 levels of depth, using `deep_bank.json`:
 *
 * `bank.regions[*] → countries[*] → cities[*] → branches[*] → accounts[*]`
 *
 * The fixture has uneven sibling sizes, empty arrays (`B4.accounts`, `LIS.branches`) and an account
 * without `balance` (`acc-05`), so index bugs show up. Some of these tests document the desired
 * behaviour and are expected to fail until the library supports it.
 */
@DisplayName("Transformations with 5+ levels of depth")
class DeepNestingTransformationTest {

    private val configuration: Configuration = DefaultJsonPathConfiguration.configurationDefault()
    private val mapper = DefaultJsonPathConfiguration.objectMapperDefault()
    private val provider = JsonPathTransformationProvider()
    private val deepBank = loadResource("transforms/data/deep_bank.json")

    private fun transform(
        vararg mappings: PathMapping,
        lookupTables: List<LookupTable> = emptyList(),
        source: String = deepBank,
    ): DocumentContext {
        val specJson =
            mapper.writeValueAsString(TransformationModel(lookupTables, mappings.toList()))
        val spec = provider.spec(specJson, configuration)
        return JsonPath.parse(provider.transform(source, spec, configuration), configuration)
    }

    private fun DocumentContext.find(path: String): Any? =
        try {
            read<Any?>(path)
        } catch (_: PathNotFoundException) {
            null
        }

    private fun DocumentContext.numbers(path: String): List<Double> =
        read<List<Any?>>(path).map { (it as Number).toDouble() }

    private fun op(operator: String, constant: Any? = null, sourcePath: String? = null) =
        SourceTransform(
            operator = operator,
            constantSourceValue = constant,
            sourcePath = sourcePath,
        )

    private fun assertRejected(block: () -> Unit) {
        val ex = assertThrows<Exception> { block() }
        assertTrue(
            ex is TransformationSpecValidationException || ex is TransformationException,
            "expected a validation/transformation error but got ${ex::class.qualifiedName}: ${ex.message}",
        )
    }

    @Nested
    @DisplayName("A. Object paths with 5 levels")
    inner class ObjectPaths {

        @Test
        fun `A1 copies a 5-level source into a 5-level target creating every parent`() {
            val result =
                transform(PathMapping("$.bank.meta.l1.l2.l3.l4.l5.value", "$.out.a.b.c.d.e"))

            assertEquals("deep", result.find("$.out.a.b.c.d.e"))
        }

        @Test
        fun `A2 creates and pads arrays when the target has fixed indexes on many levels`() {
            val result =
                transform(
                    PathMapping("$.bank.meta.l1.l2.l3.l4.l5.value", "$.out[0].a[1].b[0].c[2].d")
                )

            assertEquals("deep", result.find("$.out[0].a[1].b[0].c[2].d"))
            assertEquals(2, result.read<List<Any?>>("$.out[0].a").size)
            assertEquals(3, result.read<List<Any?>>("$.out[0].a[1].b[0].c").size)
        }

        @Test
        fun `A3 sibling targets under the same deep object do not overwrite each other`() {
            val result =
                transform(
                    PathMapping("$.bank.meta.l1.l2.l3.l4.l5.value", "$.out.a.b.c.d.x"),
                    PathMapping("$.bank.name", "$.out.a.b.c.d.y"),
                )

            assertEquals(mapOf("x" to "deep", "y" to "SF Bank"), result.find("$.out.a.b.c.d"))
        }

        @Test
        fun `A4 missing 5th-level source is skipped without error`() {
            val output =
                transform(PathMapping("$.bank.meta.l1.l2.l3.l4.l5.missing", "$.out.a.b.c.d.e"))
                    .json<Map<String, Any?>>()

            assertFalse(output.containsKey("out"))
        }

        @Test
        fun `A5 explicit null at the 5th level is written as null`() {
            val result =
                transform(PathMapping("$.bank.meta.l1.l2.l3.l4.l5.nullValue", "$.out.a.b.c.d.e"))

            val d = result.find("$.out.a.b.c.d") as Map<*, *>?
            assertTrue(d != null && d.containsKey("e"), "expected key 'e' with null value: $d")
            assertEquals(null, d!!["e"])
        }
    }

    @Nested
    @DisplayName("B. Nested wildcards with 5 levels")
    inner class NestedWildcards {

        private val accounts = "$.bank.regions[*].countries[*].cities[*].branches[*].accounts[*]"
        private val allIds = (1..8).map { "acc-%02d".format(it) }

        @Test
        fun `B1 five source wildcards into five target wildcards keep every index`() {
            val result = transform(PathMapping("$accounts.id", "$.r[*].c[*].ci[*].b[*].a[*].id"))

            assertAll(
                {
                    assertEquals(
                        listOf("acc-01", "acc-02"),
                        result.read<List<String>>("$.r[0].c[0].ci[0].b[0].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-03"),
                        result.read<List<String>>("$.r[0].c[0].ci[0].b[1].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-04", "acc-05", "acc-06"),
                        result.read<List<String>>("$.r[0].c[0].ci[1].b[0].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-07"),
                        result.read<List<String>>("$.r[0].c[1].ci[0].b[1].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-08"),
                        result.read<List<String>>("$.r[1].c[0].ci[1].b[0].a[*].id"),
                    )
                },
            )
        }

        @Test
        fun `B2 five source wildcards into four flatten branches and accounts per city`() {
            val result = transform(PathMapping("$accounts.id", "$.r[*].c[*].ci[*].a[*].id"))

            assertAll(
                {
                    assertEquals(
                        listOf("acc-01", "acc-02", "acc-03"),
                        result.read<List<String>>("$.r[0].c[0].ci[0].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-04", "acc-05", "acc-06"),
                        result.read<List<String>>("$.r[0].c[0].ci[1].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-07"),
                        result.read<List<String>>("$.r[0].c[1].ci[0].a[*].id"),
                    )
                },
                {
                    assertEquals(
                        listOf("acc-08"),
                        result.read<List<String>>("$.r[1].c[0].ci[1].a[*].id"),
                    )
                },
            )
        }

        @Test
        fun `B3a five source wildcards into three flatten per country`() {
            val result = transform(PathMapping("$accounts.id", "$.r[*].c[*].a[*].id"))

            assertAll(
                { assertEquals(allIds.take(6), result.read<List<String>>("$.r[0].c[0].a[*].id")) },
                {
                    assertEquals(listOf("acc-07"), result.read<List<String>>("$.r[0].c[1].a[*].id"))
                },
                { assertEquals(listOf("acc-08"), result.read<List<String>>("$.r[1].c[0].a[*].id")) },
            )
        }

        @Test
        fun `B3b five source wildcards into two flatten per region`() {
            val result = transform(PathMapping("$accounts.id", "$.r[*].a[*].id"))

            assertAll(
                { assertEquals(allIds.take(7), result.read<List<String>>("$.r[0].a[*].id")) },
                { assertEquals(listOf("acc-08"), result.read<List<String>>("$.r[1].a[*].id")) },
            )
        }

        @Test
        fun `B3c five source wildcards into one flatten everything in document order`() {
            val result = transform(PathMapping("$accounts.id", "$.a[*].id"))

            assertEquals(allIds, result.read<List<String>>("$.a[*].id"))
        }

        @Test
        fun `B4 siblings with different sizes produce contiguous lists without gaps`() {
            val result = transform(PathMapping("$accounts.id", "$.r[*].c[*].a[*].id"))

            val brazil = result.read<List<Map<String, Any?>>>("$.r[0].c[0].a")
            assertEquals(6, brazil.size)
            assertTrue(brazil.all { it.containsKey("id") }, "gaps found: $brazil")
        }

        @Test
        fun `B5 empty arrays in the middle of the tree leave no empty objects behind`() {
            val result = transform(PathMapping("$accounts.id", "$.a[*].id"))

            val flat = result.read<List<Any?>>("$.a")
            assertEquals(8, flat.size)
            assertTrue(flat.all { it is Map<*, *> && it.isNotEmpty() }, "junk found: $flat")
        }

        @Test
        fun `B6 an element without the leaf keeps its siblings at the right index`() {
            val result =
                transform(PathMapping("$accounts.balance", "$.r[*].c[*].ci[*].b[*].a[*].balance"))

            val rio = result.read<List<Map<String, Any?>>>("$.r[0].c[0].ci[1].b[0].a")
            assertAll(
                { assertEquals(3, rio.size) },
                { assertEquals(50, (rio[0]["balance"] as Number).toInt()) },
                { assertFalse(rio[1].containsKey("balance")) },
                { assertEquals(1200, (rio[2]["balance"] as Number).toInt()) },
            )
        }

        @Test
        fun `B6b flattening skips elements without the leaf`() {
            val result = transform(PathMapping("$accounts.balance", "$.balances[*]"))

            assertEquals(
                listOf(1500.0, 200.0, 3000.0, 50.0, 1200.0, 800.0, 2500.0),
                result.numbers("$.balances"),
            )
        }

        @Test
        fun `B7a six wildcards with a scalar array leaf keep every index`() {
            val result =
                transform(PathMapping("$accounts.tags[*]", "$.r[*].c[*].ci[*].b[*].a[*].tags[*]"))

            assertAll(
                {
                    assertEquals(
                        listOf("vip", "pf"),
                        result.find("$.r[0].c[0].ci[0].b[0].a[0].tags"),
                    )
                },
                {
                    assertEquals(
                        listOf("pj", "vip"),
                        result.find("$.r[0].c[0].ci[1].b[0].a[1].tags"),
                    )
                },
                { assertEquals(listOf("pj"), result.find("$.r[1].c[0].ci[1].b[0].a[0].tags")) },
            )
        }

        @Test
        fun `B7b six wildcards flattened into one`() {
            val result = transform(PathMapping("$accounts.tags[*]", "$.tags[*]"))

            assertEquals(
                listOf("vip", "pf", "pf", "pj", "pj", "vip", "pf", "vip", "pj"),
                result.find("$.tags"),
            )
        }

        @Test
        fun `B8 object leaves are copied as whole objects`() {
            val result = transform(PathMapping(accounts, "$.accounts[*]"))

            val copied = result.read<List<Map<String, Any?>>>("$.accounts")
            assertAll(
                { assertEquals(allIds, copied.map { it["id"] }) },
                { assertEquals(listOf("vip", "pf"), copied[0]["tags"]) },
                { assertFalse(copied[4].containsKey("balance")) },
            )
        }

        @Test
        fun `B9 two rules writing into the same target array merge fields per element`() {
            val result =
                transform(
                    PathMapping("$accounts.id", "$.a[*].id"),
                    PathMapping("$accounts.currency", "$.a[*].currency"),
                )

            val currencies = listOf("BRL", "BRL", "USD", "BRL", "EUR", "JPY", "USD", "EUR")
            assertEquals(
                allIds.zip(currencies).map { (id, cur) -> mapOf("id" to id, "currency" to cur) },
                result.find("$.a"),
            )
        }

        @Test
        fun `B10a target with more wildcards than the source is rejected`() {
            assertRejected {
                transform(
                    PathMapping("$.bank.regions[*].countries[*].code", "$.r[*].c[*].x[*].code")
                )
            }
        }

        @Test
        fun `B10b wildcard only in the target is rejected`() {
            assertRejected { transform(PathMapping("$.bank.name", "$.names[*]")) }
        }
    }

    @Nested
    @DisplayName("C. Operations at the 5th level")
    inner class Operations {

        private val accounts = "$.bank.regions[*].countries[*].cities[*].branches[*].accounts[*]"
        private val balances = listOf(1500.0, 200.0, 3000.0, 50.0, 1200.0, 800.0, 2500.0)
        private val active = listOf(true, false, true, true, false, true, true, false)

        @Test
        fun `C1 arithmetic with constants over 5-level wildcards`() {
            val b = "$accounts.balance"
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
                { assertEquals(balances.map { 3000.0 / it }, result.numbers("$.lhsDiv")) },
            )
        }

        @Test
        fun `C2 ADD with a definite sourcePath from another deep field`() {
            val result =
                transform(
                    PathMapping(
                        "$accounts.balance",
                        "$.withFee[*]",
                        additionalTransform = op("ADD", sourcePath = "$.bank.regions[0].feeRate"),
                    )
                )

            assertEquals(balances.map { it + 2 }, result.numbers("$.withFee"))
        }

        @Test
        fun `C3 string concatenation on both sides`() {
            val ids = (1..8).map { "acc-%02d".format(it) }
            val result =
                transform(
                    PathMapping(
                        "$accounts.id",
                        "$.rhs[*]",
                        additionalTransform = op("RHS_STRING_CONCAT", "-x"),
                    ),
                    PathMapping(
                        "$accounts.id",
                        "$.lhs[*]",
                        additionalTransform = op("LHS_STRING_CONCAT", "BR:"),
                    ),
                )

            assertAll(
                { assertEquals(ids.map { "$it-x" }, result.find("$.rhs")) },
                { assertEquals(ids.map { "BR:$it" }, result.find("$.lhs")) },
            )
        }

        @Test
        fun `C4 boolean operations`() {
            val a = "$accounts.active"
            val result =
                transform(
                    PathMapping(a, "$.and[*]", additionalTransform = op("AND", false)),
                    PathMapping(a, "$.or[*]", additionalTransform = op("OR", true)),
                    PathMapping(a, "$.xor[*]", additionalTransform = op("XOR", true)),
                    PathMapping(a, "$.not[*]", additionalTransform = op("NOT")),
                )

            assertAll(
                { assertEquals(active.map { false }, result.find("$.and")) },
                { assertEquals(active.map { true }, result.find("$.or")) },
                { assertEquals(active.map { !it }, result.find("$.xor")) },
                { assertEquals(active.map { !it }, result.find("$.not")) },
            )
        }

        @Test
        fun `C5 TO_EPOCHMILLIS on dates at the 5th level`() {
            val result =
                transform(
                    PathMapping(
                        "$accounts.openedAt",
                        "$.epochs[*]",
                        additionalTransform = op("TO_EPOCHMILLIS"),
                    )
                )

            val expected = (0 until 8).map { 1735689600000L + it * 86_400_000L }
            assertEquals(
                expected,
                result.read<List<Any?>>("$.epochs").map { (it as Number).toLong() },
            )
        }

        @Test
        fun `C6 lookup table inside wildcards keeps unknown keys as-is`() {
            val table =
                LookupTable(
                    TableData().apply {
                        put("BRL", "Real")
                        put("USD", "Dólar")
                        put("EUR", "Euro")
                    },
                    "currencies",
                )
            val result =
                transform(
                    PathMapping("$accounts.currency", "$.names[*]", lookupTable = "currencies"),
                    lookupTables = listOf(table),
                )

            assertEquals(
                listOf("Real", "Real", "Dólar", "Real", "Euro", "JPY", "Dólar", "Euro"),
                result.find("$.names"),
            )
        }

        @Test
        fun `C7 operation with the wrong type is rejected`() {
            assertThrows<TransformationException> {
                transform(PathMapping("$accounts.id", "$.x[*]", additionalTransform = op("ADD", 1)))
            }
        }

        @Test
        fun `C8 division by zero raises TransformationException`() {
            assertThrows<TransformationException> {
                transform(
                    PathMapping(
                        "$accounts.balance",
                        "$.x[*]",
                        additionalTransform = op("RHS_DIV", 0),
                    )
                )
            }
        }
    }

    @Nested
    @DisplayName("D. JsonPath filters and functions in depth")
    inner class FiltersAndFunctions {

        @Test
        fun `D1 filter on a 5th-level field`() {
            val result = transform(PathMapping("$..accounts[?(@.balance > 1000)].id", "$.rich"))

            assertEquals(listOf("acc-01", "acc-03", "acc-06", "acc-08"), result.find("$.rich"))
        }

        @Test
        fun `D2 deep scan into a wildcard target`() {
            val result = transform(PathMapping("$..balance", "$.balances[*]"))

            assertEquals(
                listOf(1500.0, 200.0, 3000.0, 50.0, 1200.0, 800.0, 2500.0),
                result.numbers("$.balances"),
            )
        }

        @Test
        fun `D3 functions over deep values`() {
            val result =
                transform(
                    PathMapping(
                        "$.sum($.bank.regions[0].countries[0].cities[0].branches[0].accounts[*].balance)",
                        "$.stats.l1.l2.l3.sum",
                    ),
                    PathMapping(
                        "$.bank.regions[0].countries[0].cities[1].branches[0].accounts.length()",
                        "$.stats.l1.l2.l3.count",
                    ),
                    PathMapping("$..balance.max()", "$.stats.l1.l2.l3.max"),
                )

            assertAll(
                {
                    assertEquals(1700.0, (result.find("$.stats.l1.l2.l3.sum") as Number).toDouble())
                },
                { assertEquals(3, (result.find("$.stats.l1.l2.l3.count") as Number).toInt()) },
                { assertEquals(3000.0, (result.find("$.stats.l1.l2.l3.max") as Number).toDouble()) },
            )
        }

        @Test
        fun `D4 keys with spaces and dots on deep levels`() {
            val result =
                transform(
                    PathMapping(
                        "$['bank']['meta']['a b']['c.d']['x']['y']['z']",
                        "$['out']['k 1']['k.2']['k3']['k4']['k5']",
                    )
                )

            assertEquals("special", result.find("$['out']['k 1']['k.2']['k3']['k4']['k5']"))
        }
    }

    @Nested
    @DisplayName("E. Spec and edge cases")
    inner class EdgeCases {

        private val accounts = "$.bank.regions[*].countries[*].cities[*].branches[*].accounts[*]"

        @Test
        fun `E1 constant without source written at the 5th level`() {
            val result =
                transform(
                    PathMapping(
                        target = "$.out.a.b.c.d",
                        additionalTransform = SourceTransform(constantSourceValue = "const"),
                    )
                )

            assertEquals("const", result.find("$.out.a.b.c.d"))
        }

        @Test
        fun `E2 constant and sourcePath together are rejected`() {
            assertRejected {
                transform(
                    PathMapping(
                        "$accounts.balance",
                        "$.x[*]",
                        additionalTransform =
                            op("ADD", constant = 1, sourcePath = "$.bank.regions[0].feeRate"),
                    )
                )
            }
        }

        @Test
        fun `E3 sourcePath without operator is rejected`() {
            assertRejected {
                transform(
                    PathMapping(
                        "$accounts.balance",
                        "$.x[*]",
                        additionalTransform =
                            SourceTransform(sourcePath = "$.bank.regions[0].feeRate"),
                    )
                )
            }
        }

        @Test
        @Tag("slow")
        fun `E4 ten thousand leaves at 5 levels transform within a time budget`() {
            fun level(size: Int, child: (Int) -> Map<String, Any?>) = (0 until size).map(child)
            var n = 0
            val bank =
                mapOf(
                    "bank" to
                        mapOf(
                            "regions" to
                                level(5) {
                                    mapOf(
                                        "countries" to
                                            level(5) {
                                                mapOf(
                                                    "cities" to
                                                        level(5) {
                                                            mapOf(
                                                                "branches" to
                                                                    level(5) {
                                                                        mapOf(
                                                                            "accounts" to
                                                                                level(16) {
                                                                                    mapOf(
                                                                                        "id" to
                                                                                            "acc-${n++}"
                                                                                    )
                                                                                }
                                                                        )
                                                                    }
                                                            )
                                                        }
                                                )
                                            }
                                    )
                                }
                        )
                )
            val source = mapper.writeValueAsString(bank)

            val result =
                assertTimeoutPreemptively(Duration.ofSeconds(10)) {
                    transform(PathMapping("$accounts.id", "$.a[*].id"), source = source)
                }

            assertEquals(10_000, result.read<List<Any?>>("$.a").size)
        }

        @Test
        fun `E5 facade transforms 5-level wildcards end to end`() {
            val input: Map<String, Any?> = mapper.readValue(deepBank)
            val model =
                TransformationModel(
                    pathMappings =
                        listOf(PathMapping("$accounts.id", "$.r[*].c[*].ci[*].b[*].a[*].id"))
                )

            val output = JsonEntityTransformer().transform(input, model)
            val result = JsonPath.parse(output, configuration)

            assertEquals(
                listOf("acc-04", "acc-05", "acc-06"),
                result.read<List<String>>("$.r[0].c[0].ci[1].b[0].a[*].id"),
            )
        }
    }

    private fun loadResource(path: String): String =
        requireNotNull(javaClass.classLoader.getResource(path)) { "Resource not found: $path" }
            .readText()
}
