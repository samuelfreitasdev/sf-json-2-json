package br.com.sf.json2json.webcli

import br.com.sf.json2json.transformer.JsonTransformer
import br.com.sf.json2json.transformer.SpecValidationException
import br.com.sf.json2json.transformer.TransformationException
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
 * Runs every example of the web client (the Debugger's, in `debuggerExamples.json`, and the
 * documentation's operation examples, in `operationExamples.json`) on the engine and checks the
 * result written next to it, so an example never shows something the engine no longer does.
 */
class WebClientExamplesTest {

    private val mapper = JsonMapper.builder().build()
    private val transformer = JsonTransformer()

    @TestFactory
    fun `every example gives the result written next to it`(): List<DynamicTest> =
        EXAMPLES.flatMap { file -> mapper.readTree(file).toList() }
            .flatMap { group ->
                group["examples"].toList().map { example ->
                    dynamicTest("${group["name"].asString()}: ${example["title"].asString()}") {
                        assertEquals(expectedOf(example), resultOf(example))
                    }
                }
            }

    private fun expectedOf(example: JsonNode): Any =
        example["expected"] ?: example["expectedErrors"].toList().map { it.asString() }

    private fun resultOf(example: JsonNode): Any =
        try {
            val spec = transformer.compile(mapper.writeValueAsString(example["spec"]))
            mapper.readTree(mapper.writeValueAsString(spec.transform(example["input"].toString())))
        } catch (e: SpecValidationException) {
            e.errors.map { it.code.name }
        } catch (e: TransformationException) {
            listOf(e.code.name)
        }

    companion object {
        /** Tests run in the module's folder; the build declares the file as a test input. */
        val EXAMPLES =
            listOf("debuggerExamples.json", "operationExamples.json").map {
                File("../sf-webcli/src/components/pages/$it")
            }
    }
}
