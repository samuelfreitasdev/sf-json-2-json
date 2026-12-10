package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Paths that mix a wildcard and a fixed index, in either order, read and filled with constants. */
@DisplayName("Wildcards mixed with fixed indexes")
class WildcardWithFixedIndexTest {

    private val transformer = JsonTransformer()

    private fun agencies(vararg codes: String) = codes.map { mapOf("code" to it) }

    private val regions =
        mapOf(
            "regions" to
                listOf(
                    mapOf("name" to "south", "agencies" to agencies("S0", "S1", "S2", "S3")),
                    mapOf("name" to "north", "agencies" to agencies("N0", "N1")),
                    mapOf("name" to "east", "agencies" to emptyList<Any>()),
                ),
        )

    private val names = Mapping("$.regions[*].name", "$.out[*].name")
    private val codes = Mapping("$.regions[*].agencies[*].code", "$.out[*].agencies[*].code")

    private fun flag(target: String) = Mapping(null, target, constant = "X")

    private fun transform(vararg mappings: Mapping) =
        transformer.transform(regions, MappingSpec(mappings = mappings.toList()))

    private fun out(vararg regions: Map<String, Any?>) = mapOf("out" to regions.toList())

    @Test
    fun `reads a fixed index under a wildcard from the parents that have it`() {
        val output = transform(Mapping("$.regions[*].agencies[3].code", "$.out[*].fourth"))

        assertEquals(out(mapOf("fourth" to "S3")), output)
    }

    @Test
    fun `reads a wildcard under a fixed index`() {
        val output = transform(Mapping("$.regions[1].agencies[*].code", "$.northCodes[*]"))

        assertEquals(mapOf("northCodes" to listOf("N0", "N1")), output)
    }

    @Test
    fun `fills a fixed index under a wildcard only in the parents where that element exists`() {
        val output = transform(flag("$.out[*].agencies[3].flag"), names, codes)

        assertEquals(
            out(
                mapOf(
                    "name" to "south",
                    "agencies" to agencies("S0", "S1", "S2") + mapOf("code" to "S3", "flag" to "X"),
                ),
                mapOf("name" to "north", "agencies" to agencies("N0", "N1")),
                mapOf("name" to "east"),
            ),
            output,
        )
    }

    @Test
    fun `fills every element of the list under a fixed index`() {
        val output = transform(names, codes, flag("$.out[1].agencies[*].flag"))

        assertEquals(
            listOf(mapOf("code" to "N0", "flag" to "X"), mapOf("code" to "N1", "flag" to "X")),
            (output["out"] as List<*>)[1].let { (it as Map<*, *>)["agencies"] },
        )
        assertEquals(
            agencies("S0", "S1", "S2", "S3"),
            (output["out"] as List<*>)[0].let { (it as Map<*, *>)["agencies"] },
        )
    }

    @Test
    fun `writes nothing when the fixed index is past the end of the list`() {
        val output = transform(names, codes, flag("$.out[5].agencies[*].flag"))

        assertEquals(transform(names, codes), output)
    }
}
