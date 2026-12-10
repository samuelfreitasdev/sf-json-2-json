package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.core.transformer.model.ProcessorStep
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Errors say which mapping, by its index in `mappings`, they come from. */
@DisplayName("Where an error comes from")
class ErrorLocationTest {

    @Test
    fun `gives each spec error the index of its mapping, and none to a badly named table`() {
        val spec =
            MappingSpec(
                mappings =
                    listOf(
                        Mapping("$.a", "$.ok"),
                        Mapping("$.a[?(@.x", "$.b"),
                        Mapping("$.a", "$.c", operation = Operation(operator = "POW", operand = 2)),
                        Mapping("$.a", "$.d", lookup = "missing"),
                    ),
                lookups = mapOf("1bad" to emptyMap()),
            )

        val error = assertThrows<SpecValidationException> { JsonTransformer().validate(spec) }

        assertEquals(
            listOf(
                ErrorCode.INVALID_PATH to 1,
                ErrorCode.UNKNOWN_OPERATOR to 2,
                ErrorCode.INVALID_LOOKUP_NAME to null,
                ErrorCode.UNKNOWN_LOOKUP to 3,
            ),
            error.errors.map { it.code to it.mapping },
        )
    }

    @Test
    fun `names the mapping whose operation failed on the input`() {
        val spec =
            MappingSpec(
                mappings =
                    listOf(
                        Mapping("$.a", "$.b"),
                        Mapping(
                            "$.a",
                            "$.c",
                            operation = Operation(operator = "DIVIDE", operand = 0),
                        ),
                    ),
            )

        val error =
            assertThrows<TransformationException> {
                JsonTransformer().compile(spec).transform("""{"a": 1}""")
            }

        assertEquals(ErrorCode.OPERATION_FAILED, error.code)
        assertEquals(1, error.mapping)
    }

    @Test
    fun `names the mapping of a list element that failed, not the element`() {
        val spec =
            MappingSpec(
                mappings =
                    listOf(
                        Mapping("$.items[*].text", "$.out[*].text"),
                        Mapping(
                            "$.items[*].n",
                            "$.out[*].half",
                            operation = Operation(operator = "DIVIDE", operand = 0),
                        ),
                    ),
            )

        val error =
            assertThrows<TransformationException> {
                JsonTransformer()
                    .compile(spec)
                    .trace("""{"items": [{"text": "x", "n": 2}, {"text": "y", "n": 4}]}""")
            }

        assertEquals(1, error.mapping)
    }

    @Test
    fun `names no mapping when a pre-processor fails`() {
        val spec =
            MappingSpec(
                mappings = listOf(Mapping("$.a", "$.b")),
                preProcessors = listOf(ProcessorStep("UNWRAP", mapOf("path" to "$.data"))),
            )

        val error =
            assertThrows<TransformationException> {
                JsonTransformer().compile(spec).transform("""{"data": 1}""")
            }

        assertNull(error.mapping)
    }
}
