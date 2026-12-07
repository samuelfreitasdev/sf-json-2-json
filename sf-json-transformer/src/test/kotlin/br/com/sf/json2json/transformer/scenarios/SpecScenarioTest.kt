package br.com.sf.json2json.transformer.scenarios

import br.com.sf.json2json.transformer.api.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows

/**
 * Runs every scenario in `src/test/resources/transforms/scenarios`: one JSON file per spec, with
 * many mappings and operations together, its `input` and either the `expected` output or the
 * `expectedError` class name. To add a case, add a file.
 */
@DisplayName("Specs combining several mappings and operations")
class SpecScenarioTest {

    private val configuration = DefaultJsonPathConfiguration.configurationDefault()
    private val provider = JsonPathTransformationProvider()

    // A plain mapper: the library's default one omits nulls, and nulls are part of the output.
    private val mapper = ObjectMapper()

    @TestFactory
    fun scenarios(): List<DynamicTest> =
        scenarioFiles().map { file ->
            val scenario = mapper.readTree(file)
            dynamicTest(scenario["description"].asText()) { run(scenario) }
        }

    private fun run(scenario: JsonNode) {
        val input = scenario["input"].toString()
        val spec = scenario["spec"].toString()
        val expectedError = scenario["expectedError"]?.asText()

        // Tracing must not change the result: every scenario runs with and without it.
        for (transform in listOf(::transform, ::transformWithTrace)) {
            if (expectedError != null) {
                val error = assertThrows<Exception> { transform(spec, input) }
                assertEquals(expectedError, error::class.simpleName, error.message)
            } else {
                assertEquals(scenario["expected"], mapper.valueToTree(transform(spec, input)))
            }
        }
    }

    private fun transform(spec: String, input: String): Map<String, Any?> =
        provider.transform(input, provider.spec(spec, configuration), configuration)

    private fun transformWithTrace(spec: String, input: String): Map<String, Any?> =
        provider.transformWithTrace(input, provider.spec(spec, configuration), configuration).output

    private fun scenarioFiles(): List<File> {
        val dir = requireNotNull(javaClass.classLoader.getResource(SCENARIOS)) { SCENARIOS }
        return File(dir.toURI()).listFiles { f -> f.extension == "json" }!!.sortedBy { it.name }
    }

    private companion object {
        const val SCENARIOS = "transforms/scenarios"
    }
}
