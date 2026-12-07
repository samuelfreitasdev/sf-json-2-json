package br.com.sf.json2json.transformer.deep.support

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows

/** Base class for the 5-level transformation tests: runs specs against [DeepBankFixture]. */
abstract class DeepTransformationTest {

    protected val configuration: Configuration = DeepBankFixture.configuration
    protected val mapper = DefaultJsonPathConfiguration.objectMapperDefault()
    protected val provider = JsonPathTransformationProvider()

    /** The fixture as text, for transformations. */
    protected val deepBank: String = DeepBankFixture.json

    /** The parsed fixture, for expected values. */
    protected val source: DocumentContext = DeepBankFixture.source

    protected fun transform(
        vararg mappings: PathMapping,
        lookupTables: List<LookupTable> = emptyList(),
        input: String = deepBank,
        transformer: JsonPathTransformationProvider = provider,
    ): DocumentContext {
        val specJson =
            mapper.writeValueAsString(TransformationModel(lookupTables, mappings.toList()))
        val spec = transformer.spec(specJson, configuration)
        return JsonPath.parse(transformer.transform(input, spec, configuration), configuration)
    }

    protected fun op(operator: String, constant: Any? = null, sourcePath: String? = null) =
        SourceTransform(
            operator = operator,
            constantSourceValue = constant,
            sourcePath = sourcePath,
        )

    /** Asserts that building the spec or running it fails with a library error. */
    protected fun assertRejected(block: () -> Unit) {
        val ex = assertThrows<Exception> { block() }
        assertTrue(
            ex is TransformationSpecValidationException || ex is TransformationException,
            "expected a validation/transformation error but got ${ex::class.qualifiedName}: ${ex.message}",
        )
    }

    /**
     * For every concrete match of [sourcePath] in the fixture, checks that [result] holds the same
     * value at the target path built from the match's array indexes.
     */
    protected fun assertSameAtIndexes(
        sourcePath: String,
        result: DocumentContext,
        target: (List<Int>) -> String,
    ) {
        val matches = source.concretePaths(sourcePath)
        assertTrue(matches.isNotEmpty(), "no matches for $sourcePath")
        val mismatches =
            matches.mapNotNull { path ->
                val targetPath = target(indexesOf(path))
                val expected = source.read<Any?>(path)
                val actual = result.find(targetPath)
                if (expected == actual) null else "$targetPath: expected $expected, got $actual"
            }
        assertTrue(
            mismatches.isEmpty(),
            "${mismatches.size}/${matches.size} mismatches:\n" +
                mismatches.take(10).joinToString("\n"),
        )
    }

    /**
     * For every concrete group (a region, country or city), checks that the flattened [suffix]
     * values under it match the list found in [result] at the target built from the group's
     * indexes. Empty groups are skipped.
     */
    protected fun assertGrouped(
        groupPath: String,
        suffix: String,
        result: DocumentContext,
        target: (List<Int>) -> String,
    ) {
        var checked = 0
        val mismatches =
            source.concretePaths(groupPath).mapNotNull { group ->
                val expected = source.list("$group.$suffix")
                if (expected.isEmpty()) return@mapNotNull null
                checked++
                val targetPath = target(indexesOf(group))
                val actual = result.find(targetPath)
                if (expected == actual) null else "$targetPath: expected $expected, got $actual"
            }
        assertTrue(checked > 0, "no groups checked for $groupPath")
        assertTrue(
            mismatches.isEmpty(),
            "${mismatches.size}/$checked mismatches:\n" + mismatches.take(10).joinToString("\n"),
        )
    }
}
