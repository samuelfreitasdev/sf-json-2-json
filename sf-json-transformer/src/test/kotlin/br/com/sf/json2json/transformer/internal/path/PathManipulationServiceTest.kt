package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.DefaultJsonPathConfiguration
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PathManipulationServiceTest {

    private val service = PathManipulationService()
    private val configuration = DefaultJsonPathConfiguration.configurationDefault()

    private fun parse(json: String) = JsonPath.parse(json, configuration)

    private val stores =
        parse(
            """
            { "stores": [
                { "sections": [ { "items": ["a", "b"] }, { "items": ["c"] } ] },
                { "sections": [ { "items": ["d"] } ] }
            ] }
            """,
        )

    @Test
    fun `same number of wildcards keeps every index`() {
        val expanded =
            service.expandArrayPaths(
                "$.stores[*].sections[*].items[*]",
                "$.out[*].groups[*].values[*]",
                stores,
            )

        assertEquals(
            listOf(
                "$.out[0].groups[0].values[0]",
                "$.out[0].groups[0].values[1]",
                "$.out[0].groups[1].values[0]",
                "$.out[1].groups[0].values[0]",
            ),
            expanded.map { it.target },
        )
        assertEquals("$['stores'][0]['sections'][1]['items'][0]", expanded[2].source)
    }

    @Test
    fun `each element comes with its value and its target split, read once for all`() {
        val expanded =
            service.expand(Mapping("$.stores[*].sections[*].items[*]", "$.out[*].all[*]"), stores)

        assertEquals(listOf("a", "b", "c", "d"), expanded.map { it.value })
        assertEquals(
            expanded.map { JsonPath.compile(it.mapping.target).path },
            expanded.map { PathSegment.text(it.target!!) },
        )
    }

    @Test
    fun `a target that is not definite once resolved is left to compile for each element`() {
        val source = parse("""{ "stores": [ { "name": "a" }, { "name": "b" } ] }""")

        val expanded = service.expand(Mapping("$.stores[*].name", "$.out[*][?(@.x)]"), source)

        assertEquals(listOf(null, null), expanded.map { it.target })
    }

    @Test
    fun `fewer target wildcards flatten the innermost levels`() {
        val expanded =
            service.expandArrayPaths("$.stores[*].sections[*].items[*]", "$.out[*].all[*]", stores)

        assertEquals(
            listOf("$.out[0].all[0]", "$.out[0].all[1]", "$.out[0].all[2]", "$.out[1].all[0]"),
            expanded.map { it.target },
        )
    }

    @Test
    fun `single target wildcard flattens everything`() {
        val expanded =
            service.expandArrayPaths("$.stores[*].sections[*].items[*]", "$.all[*]", stores)

        assertEquals((0..3).map { "$.all[$it]" }, expanded.map { it.target })
    }

    @Test
    fun `elements without the path keep the parent index`() {
        val source = parse("""[ { "ids": [1] }, { "other": true }, { "ids": [2, 3] } ]""")

        val expanded = service.expandArrayPaths("$[*].ids[*]", "$.out[*].codes[*]", source)

        assertEquals(
            listOf("$.out[0].codes[0]", "$.out[2].codes[0]", "$.out[2].codes[1]"),
            expanded.map { it.target },
        )
    }

    @Test
    fun `no matches produce no mappings`() {
        assertEquals(
            emptyList<Mapping>(),
            service.expandArrayPaths("$.missing[*].ids[*]", "$.out[*].codes[*]", stores),
        )
    }

    @Test
    fun `single source wildcard keeps every index`() {
        val source = parse("""{ "stores": [ { "name": "a" }, { }, { "name": "c" } ] }""")

        val expanded = service.expandArrayPaths("$.stores[*].name", " $.names[*] ", source)

        assertEquals(listOf("$.names[0]", "$.names[2]"), expanded.map { it.target })
    }

    @Test
    fun `more target wildcards than source wildcards is returned unchanged`() {
        val mapping =
            service.expandArrayPaths("$.stores[*].sections[*]", "$.a[*].b[*].c[*]", stores)

        assertEquals(
            listOf(Mapping(source = "$.stores[*].sections[*]", target = "$.a[*].b[*].c[*]")),
            mapping,
        )
    }
}
