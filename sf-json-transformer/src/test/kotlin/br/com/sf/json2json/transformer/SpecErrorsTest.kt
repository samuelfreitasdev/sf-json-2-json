package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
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
                            additionalTransform =
                                SourceTransform(operator = "POW", constantSourceValue = 2),
                        ),
                        PathMapping("$.a", "$.d", lookupTable = "missing"),
                    ),
                lookupTables = listOf(LookupTable("1bad", emptyMap())),
            )

        val error =
            assertThrows<TransformationSpecValidationException> {
                JsonEntityTransformer().validate(spec)
            }

        assertEquals(
            listOf(
                ErrorCode.INVALID_JSON_PATH,
                ErrorCode.INVALID_OPERATOR,
                ErrorCode.INVALID_TABLE_NAME,
                ErrorCode.INVALID_LOOKUP_TABLE_REF,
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
        val provider = JsonPathTransformationProvider()

        val error =
            assertThrows<TransformationSpecValidationException> {
                provider.spec("[1, 2]", JsonEntityTransformer.defaultConfiguration)
            }

        assertEquals(listOf(ErrorCode.INVALID_SPEC), error.errors.map { it.code })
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
