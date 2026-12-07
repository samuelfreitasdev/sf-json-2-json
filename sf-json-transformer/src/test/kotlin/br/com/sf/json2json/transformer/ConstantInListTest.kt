package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * A constant whose target has wildcards fills every element the other mappings put in the output,
 * whatever its position in the spec.
 */
@DisplayName("Constants written into lists")
class ConstantInListTest {

    private val transformer = JsonEntityTransformer()

    private val regions =
        mapOf(
            "regions" to
                listOf(
                    mapOf(
                        "name" to "south",
                        "agencies" to
                            listOf(
                                mapOf(
                                    "code" to "A1",
                                    "accounts" to listOf(mapOf("id" to 1), mapOf("id" to 2)),
                                ),
                                mapOf("code" to "A2", "accounts" to listOf(mapOf("id" to 3))),
                            ),
                    ),
                    mapOf(
                        "name" to "north",
                        "agencies" to listOf(mapOf("code" to "B1", "accounts" to emptyList<Any>())),
                    ),
                    mapOf("name" to "east", "agencies" to emptyList<Any>()),
                )
        )

    private val names = PathMapping("$.regions[*].name", "$.out[*].name")
    private val codes = PathMapping("$.regions[*].agencies[*].code", "$.out[*].agencies[*].code")
    private val accounts =
        PathMapping(
            "$.regions[*].agencies[*].accounts[*].id",
            "$.out[*].agencies[*].accounts[*].id",
        )

    private fun constant(target: String, value: Any) =
        PathMapping(
            null,
            target,
            additionalTransform = SourceTransform(constantSourceValue = value),
        )

    private fun transform(vararg mappings: PathMapping) =
        transformer.transform(regions, TransformationModel(pathMappings = mappings.toList()))

    @Suppress("UNCHECKED_CAST")
    private fun Any?.list(key: String) = (this as Map<String, Any?>)[key] as List<Any?>

    @Suppress("UNCHECKED_CAST")
    private fun Any?.field(key: String) = (this as Map<String, Any?>)[key]

    @Test
    fun `fills every element when the constant comes before the mapping that creates the list`() {
        val output = transform(constant("$.out[*].currency", "BRL"), names)

        assertEquals(listOf("BRL", "BRL", "BRL"), output.list("out").map { it.field("currency") })
        assertEquals(listOf("south", "north", "east"), output.list("out").map { it.field("name") })
    }

    @Test
    fun `fills every element when the constant comes after the mapping that creates the list`() {
        val output = transform(names, constant("$.out[*].currency", "BRL"))

        assertEquals(listOf("BRL", "BRL", "BRL"), output.list("out").map { it.field("currency") })
    }

    @Test
    fun `fills every element two levels deep and skips parents without the inner list`() {
        val output = transform(constant("$.out[*].agencies[*].bank", "SF"), names, codes)

        val agencies = output.list("out").map { region -> region.field("agencies") }
        assertEquals(
            listOf(listOf("SF", "SF"), listOf("SF"), null),
            agencies.map { list -> (list as List<*>?)?.map { it.field("bank") } },
        )
    }

    @Test
    fun `fills every element three levels deep`() {
        val output =
            transform(constant("$.out[*].agencies[*].accounts[*].active", true), codes, accounts)

        val southAccounts =
            output.list("out")[0].list("agencies").map { agency ->
                agency.list("accounts").map { it.field("active") }
            }
        assertEquals(listOf(listOf(true, true), listOf(true)), southAccounts)
    }

    @Test
    fun `writes nothing when no mapping puts the list in the output`() {
        val output = transform(constant("$.out[*].currency", "BRL"))

        assertEquals(emptyMap<String, Any?>(), output)
    }

    @Test
    fun `keeps a constant without wildcards in its place, so a later mapping overwrites it`() {
        val output =
            transform(constant("$.label", "first"), PathMapping("$.regions[0].name", "$.label"))

        assertEquals("south", output["label"])
    }

    @Test
    fun `rejects a constant whose target is not a valid JsonPath`() {
        assertThrows<TransformationSpecValidationException> {
            transform(constant("$.out[?(@", "BRL"))
        }
    }
}
