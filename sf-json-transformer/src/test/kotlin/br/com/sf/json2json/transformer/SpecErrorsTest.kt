package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import java.util.ResourceBundle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** An invalid spec is reported as a list of errors with stable codes, readable by code. */
@DisplayName("Spec errors")
class SpecErrorsTest {

    @Test
    fun `lists every error of the spec with its code, mapping by mapping, then the tables`() {
        val spec =
            MappingSpec(
                mappings =
                    listOf(
                        Mapping("$.a[?(@.x", "$.b"),
                        Mapping(
                            "$.a",
                            "$.c",
                            operation = Operation(operator = "POW", operand = 2),
                        ),
                        Mapping("$.a", "$.d", lookup = "missing"),
                    ),
                lookups = mapOf("1bad" to emptyMap()),
            )

        val error = assertThrows<SpecValidationException> { JsonTransformer().validate(spec) }

        assertEquals(
            listOf(
                ErrorCode.INVALID_PATH,
                ErrorCode.UNKNOWN_OPERATOR,
                ErrorCode.INVALID_LOOKUP_NAME,
                ErrorCode.UNKNOWN_LOOKUP,
            ),
            error.errors.map { it.code },
        )
        assertEquals(
            error.errors.joinToString("\n") { "${it.code}: ${it.description}" },
            error.message,
        )
    }

    @Test
    fun `reports a spec that is not a spec at all as one unreadable-spec error`() {
        val error = assertThrows<SpecValidationException> { JsonTransformer().compile("[1, 2]") }

        assertEquals(listOf(ErrorCode.SPEC_NOT_READABLE), error.errors.map { it.code })
    }

    @Test
    fun `reports an operation without an operator as an unreadable spec`() {
        val spec = """{"mappings": [{"source": "$.a", "target": "$.b", "operation": {}}]}"""

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertEquals(listOf(ErrorCode.SPEC_NOT_READABLE), error.errors.map { it.code })
    }

    @Test
    fun `reports a spec in the old format as unreadable instead of running no mappings`() {
        val spec = """{"pathMappings": [{"source": "$.a", "target": "$.b"}]}"""

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertEquals(listOf(ErrorCode.SPEC_NOT_READABLE), error.errors.map { it.code })
        assertTrue("pathMappings" in error.errors.single().description)
    }

    @Test
    fun `reports a misspelled mapping field as unreadable instead of ignoring it`() {
        val spec =
            """
            {"lookups": {"s": {"A": "x"}},
             "mappings": [{"source": "$.a", "target": "$.b", "lookupTable": "s"}]}
            """

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertTrue("lookupTable" in error.errors.single().description)
    }

    @Test
    fun `reports a lookup whose table is null as not defined`() {
        val spec =
            """{"lookups": {"codes": null}, "mappings": [{"source": "$.a", "target": "$.b", "lookup": "codes"}]}"""

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertEquals(listOf(ErrorCode.UNKNOWN_LOOKUP), error.errors.map { it.code })
    }

    @Test
    fun `reports a lookup defined twice as an unreadable spec`() {
        val spec =
            """
            {
              "lookups": { "statuses": { "P": "PAID" }, "statuses": { "C": "CANCELLED" } },
              "mappings": [{ "source": "$.status", "target": "$.status", "lookup": "statuses" }]
            }
            """

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertEquals(listOf(ErrorCode.SPEC_NOT_READABLE), error.errors.map { it.code })
        assertTrue("statuses" in error.errors.single().description)
    }

    @Test
    fun `has a message for every error code`() {
        val bundle = ResourceBundle.getBundle("jsonpath_transformer_resource_bundle")

        assertEquals(
            emptyList<ErrorCode>(),
            ErrorCode.entries.filterNot { bundle.containsKey(it.name) },
        )
    }
}
