package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** The output is always a JSON object, so every target names one of its fields. */
@DisplayName("Targets inside the output object")
class TargetInOutputTest {

    private val transformer = JsonTransformer()

    private fun codes(vararg mappings: Mapping) =
        assertThrows<SpecValidationException> {
                transformer.compile(MappingSpec(mappings = mappings.toList()))
            }
            .errors
            .map { it.code }

    @Test
    fun `rejects the root as a target, from a source or a constant`() {
        assertEquals(
            listOf(ErrorCode.TARGET_OUTSIDE_OBJECT, ErrorCode.TARGET_OUTSIDE_OBJECT),
            codes(Mapping("$.a", "$"), Mapping(target = "$", constant = 1)),
        )
    }

    @Test
    fun `rejects targets that treat the output as a list`() {
        assertEquals(
            listOf(ErrorCode.TARGET_OUTSIDE_OBJECT, ErrorCode.TARGET_OUTSIDE_OBJECT),
            codes(Mapping("$.a", "$[0]"), Mapping("$[*].n", "$[*].n")),
        )
    }

    @Test
    fun `writes fields in dot notation and in single- or double-quoted bracket notation`() {
        val output =
            transformer
                .compile(
                    MappingSpec(
                        mappings =
                            listOf(
                                Mapping("$.a", "$.dot"),
                                Mapping("$.a", "$['single quoted']"),
                                Mapping("$.a", "$[\"double quoted\"]"),
                                Mapping("$.a", "$.nested[\"it's\"]"),
                            ),
                    ),
                )
                .transform("""{ "a": 1 }""")

        assertEquals(
            mapOf(
                "dot" to 1,
                "single quoted" to 1,
                "double quoted" to 1,
                "nested" to mapOf("it's" to 1),
            ),
            output,
        )
    }
}
