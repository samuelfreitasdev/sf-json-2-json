package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TransformationsTest {

    private val configuration: Configuration = DefaultJsonPathConfiguration.configurationDefault()
    private val provider = JsonPathTransformationProvider()

    private fun transform(specPath: String, source: String): DocumentContext {
        val spec = provider.spec(loadResource(specPath), configuration)
        val transformed = provider.transform(source, spec, configuration)
        return JsonPath.parse(transformed, configuration)
    }

    @Test
    fun `maps simple paths, constants and filter expressions`() {
        val result =
            transform(
                "transforms/spec/simple_spec.json",
                loadResource("transforms/data/bank_account_details.json"),
            )

        assertEquals("91919101-1", result.read<String>("$.key"))
        assertEquals("UTC", result.read<String>("$.timezone"))
        // filter expressions are indefinite paths, so JsonPath always returns a list
        assertEquals(listOf(2000.0), result.read<List<Double>>("$.starterValue"))
        assertEquals(listOf(1000.0), result.read<List<Double>>("$.statements[0].currentValue"))
    }

    @Test
    fun `missing source fields are skipped without failing the transformation`() {
        val sourceWithoutAccount = """{ "statement": [ { "order": 0, "value": 10.0 } ] }"""

        val result = transform("transforms/spec/simple_spec.json", sourceWithoutAccount)
        val output = result.json<Map<String, Any?>>()

        assertFalse(output.containsKey("key"))
        assertEquals("UTC", output["timezone"])
        assertEquals(listOf(10.0), output["starterValue"])
    }

    @Test
    fun `wildcard source is expanded into wildcard target`() {
        val result =
            transform(
                "transforms/spec/wildcard_target_spec.json",
                loadResource("transforms/data/bank_agencies.json"),
            )

        assertEquals(
            listOf("ny12345", "tx12345", "jp12345"),
            result.read<List<String>>("$.agency[*].key"),
        )
        assertEquals((1..10).map { "id$it" }, result.read<List<String>>("$.flatten[*].code"))
    }

    @Test
    fun `nested wildcards keep the parent index`() {
        val result =
            transform(
                "transforms/spec/nested_wildcard_spec.json",
                loadResource("transforms/data/bank_agencies.json"),
            )

        assertEquals(
            listOf("id1", "id2", "id3", "id4"),
            result.read<List<String>>("$.agency[0].codes"),
        )
        assertEquals(
            listOf("id5", "id6", "id7", "id8"),
            result.read<List<String>>("$.agency[1].codes"),
        )
        assertEquals(listOf("id9", "id10"), result.read<List<String>>("$.agency[2].codes"))
    }

    @Test
    fun `applies operations and lookup tables`() {
        val source =
            """
            {
              "a": 10, "b": 3, "name": "john", "active": true,
              "createdAt": "2025-01-01T00:00:00Z", "country": "BR"
            }
            """
        val output =
            transform("transforms/spec/operations_spec.json", source).json<Map<String, Any?>>()

        assertEquals(13, (output["sum"] as Number).toInt())
        assertEquals(6, (output["rhsSub"] as Number).toInt())
        assertEquals(-6, (output["lhsSub"] as Number).toInt())
        assertEquals("hi john", output["greeting"])
        assertEquals(false, output["inactive"])
        assertEquals(1735689600000L, (output["createdAtEpoch"] as Number).toLong())
        assertEquals("Brazil", output["countryName"])
    }

    @Test
    fun `spec without target is rejected`() {
        assertThrows<TransformationSpecValidationException> {
            provider.spec("""{ "pathMappings": [ { "source": "$.a" } ] }""", configuration)
        }
    }

    @Test
    fun `spec with unknown operator is rejected`() {
        val spec =
            """
            { "pathMappings": [ {
                "source": "$.a", "target": "$.b",
                "additionalTransform": { "operator": "FOO", "constantSourceValue": 1 }
            } ] }
            """
        assertThrows<TransformationSpecValidationException> { provider.spec(spec, configuration) }
    }

    @Test
    fun `entity transformer facade transforms maps using a model`() {
        val transformer = JsonEntityTransformer()
        val model = TransformationModel(pathMappings = listOf(PathMapping("$.a.b", "$.x.y")))

        val output = transformer.transform(mapOf("a" to mapOf("b" to 1)), model)

        assertEquals(mapOf("x" to mapOf("y" to 1)), output)
    }

    private fun loadResource(path: String): String =
        requireNotNull(TransformationsTest::class.java.classLoader.getResource(path)) {
                "Resource not found: $path"
            }
            .readText()
}
