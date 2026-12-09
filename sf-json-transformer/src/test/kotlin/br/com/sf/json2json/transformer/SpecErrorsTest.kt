package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.Operation
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import java.util.ResourceBundle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** An invalid spec is reported as a list of errors with stable codes, readable by code. */
@DisplayName("Spec errors")
class SpecErrorsTest {

    @Test
    fun `lists every error of the spec with its code, mapping by mapping, then the tables`() {
        val spec =
            TransformationModel(
                pathMappings =
                    listOf(
                        PathMapping("$.a[?(@.x", "$.b"),
                        PathMapping(
                            "$.a",
                            "$.c",
                            operation = Operation(operator = "POW", operand = 2),
                        ),
                        PathMapping("$.a", "$.d", lookupTable = "missing"),
                    ),
                lookupTables = listOf(LookupTable("1bad", emptyMap())),
            )

        val error = assertThrows<SpecValidationException> { JsonTransformer().validate(spec) }

        assertEquals(
            listOf(
                ErrorCode.INVALID_PATH,
                ErrorCode.UNKNOWN_OPERATOR,
                ErrorCode.INVALID_TABLE_NAME,
                ErrorCode.UNKNOWN_LOOKUP_TABLE,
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
        val spec = """{"pathMappings": [{"source": "$.a", "target": "$.b", "operation": {}}]}"""

        val error = assertThrows<SpecValidationException> { JsonTransformer().compile(spec) }

        assertEquals(listOf(ErrorCode.SPEC_NOT_READABLE), error.errors.map { it.code })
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
