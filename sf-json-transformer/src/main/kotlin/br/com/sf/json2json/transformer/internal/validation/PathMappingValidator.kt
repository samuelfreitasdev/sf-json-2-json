package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil
import com.jayway.jsonpath.JsonPath

/** Checks a mapping's source and target paths: valid JsonPath, writable target, wildcard counts. */
internal class PathMappingValidator : MappingRule {

    override fun validate(mapping: PathMapping): List<ValidationError> {
        // A mapping without a source (a constant) still writes to its target.
        val source = mapping.source?.takeUnless { it.isEmpty() }
        val syntaxErrors = listOfNotNull(source, mapping.target).flatMap(::invalidPath)
        // The other rules compile the paths again, so they only run on valid ones.
        if (source == null) return syntaxErrors + missingValue(mapping)
        if (mapping.constant != null)
            return syntaxErrors + ValidationError.of(ErrorCode.CONSTANT_WITH_SOURCE, mapping.target)
        if (syntaxErrors.isNotEmpty()) return syntaxErrors

        return targetNotWritable(mapping.target) + validateWildcardRules(source, mapping.target)
    }

    /** A target must point to a single place, or to the elements of a list with `[*]`. */
    private fun targetNotWritable(target: String): List<ValidationError> =
        if (JsonPath.compile(target).isDefinite || JsonPathWildcardUtil.isArrayWildCard(target))
            emptyList()
        else listOf(ValidationError.of(ErrorCode.TARGET_NOT_DEFINITE_OR_WILDCARD, target))

    private fun validateWildcardRules(source: String, target: String): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        val isSrcArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(source)
        val isTargetArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(target)

        val srcWildcards = countWildcards(source)
        val targetWildcards = countWildcards(target)
        if (isSrcArrayWildCard && targetWildcards > srcWildcards) {
            errors.add(
                ValidationError.of(
                    ErrorCode.TARGET_HAS_MORE_WILDCARDS,
                    target,
                    targetWildcards,
                    source,
                    srcWildcards,
                ),
            )
        }

        // An indefinite source without [*] (deep scan `..` or a filter) yields a flat list, which
        // can be spread into a target with exactly one wildcard.
        val isFlatListSource = !isSrcArrayWildCard && targetWildcards == 1 && isIndefinite(source)

        if (isTargetArrayWildCard && !isSrcArrayWildCard && !isFlatListSource) {
            errors.add(
                ValidationError.of(
                    ErrorCode.WILDCARD_TARGET_WITHOUT_LIST_SOURCE,
                    source,
                    isSrcArrayWildCard,
                    target,
                    isTargetArrayWildCard,
                ),
            )
        }

        return errors
    }

    /** Without a source, the mapping writes its constant, which must be a scalar. */
    private fun missingValue(input: PathMapping): List<ValidationError> =
        when {
            input.constant == null ->
                listOf(ValidationError.of(ErrorCode.MISSING_SOURCE, input.target))
            !ScalarTypeValidator.isScalar(input.constant) ->
                listOf(ValidationError.of(ErrorCode.CONSTANT_NOT_SCALAR))
            else -> emptyList()
        }

    private fun invalidPath(path: String): List<ValidationError> =
        try {
            JsonPath.compile(path)
            emptyList()
        } catch (e: RuntimeException) {
            // InvalidPathException, or IllegalArgumentException for an empty path
            listOf(ValidationError.of(ErrorCode.INVALID_PATH, path, e.message))
        }

    private fun isIndefinite(path: String): Boolean = runCatching {
        !JsonPath.compile(path).isDefinite
    }
        .getOrDefault(false)

    private fun countWildcards(path: String): Int =
        WILDCARD.findAll(path.replace("\\s".toRegex(), "")).count()

    private companion object {
        val WILDCARD = Regex("""\[\*]""")
    }
}
