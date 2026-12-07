package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** A path that is not valid JSONPath is reported by the spec validation, with the other errors. */
@DisplayName("Invalid JSONPath in a spec")
class InvalidPathTest {

    private val transformer = JsonEntityTransformer()

    private fun rejects(vararg mappings: PathMapping): String {
        val error =
            assertThrows<TransformationSpecValidationException> {
                transformer.transform(
                    mapOf("a" to 1),
                    TransformationModel(pathMappings = mappings.toList()),
                )
            }
        return error.message.orEmpty()
    }

    @Test
    fun `rejects a source with an unclosed filter`() {
        val message = rejects(PathMapping("$.a[?(@.x", "$.b"))

        assertTrue("$.a[?(@.x" in message, message)
    }

    @Test
    fun `rejects an empty target`() {
        val message = rejects(PathMapping("$.a", ""))

        assertTrue("INVALID_JSON_PATH" in message || "syntactically" in message, message)
    }

    @Test
    fun `rejects an empty target of a constant`() {
        val constant =
            PathMapping(null, "", additionalTransform = SourceTransform(constantSourceValue = 1))

        assertTrue("syntactically" in rejects(constant))
    }

    @Test
    fun `rejects an empty operand path`() {
        val mapping =
            PathMapping(
                "$.a",
                "$.b",
                additionalTransform = SourceTransform(operator = "ADD", sourcePath = ""),
            )

        assertTrue("syntactically" in rejects(mapping))
    }

    @Test
    fun `reports every invalid path of the spec, not only the first`() {
        val message =
            rejects(
                PathMapping("$.a[?(@.x", "$.b"),
                PathMapping("$.a", "$.c[?(@.y"),
                PathMapping("$.a", "$.d[*]"),
            )

        assertTrue("$.a[?(@.x" in message, message)
        assertTrue("$.c[?(@.y" in message, message)
        assertTrue("$.d[*]" in message, message)
    }
}
