package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.path.JsonPathWildcardUtil
import com.jayway.jsonpath.JsonPath

/** Checks a mapping's source and target paths: valid JsonPath, writable target, wildcard counts. */
internal class MappingValidator : MappingRule {

    override fun validate(mapping: Mapping): List<ValidationError> {
        // A mapping without a source (a constant) still writes to its target.
        val source = mapping.source?.takeUnless { it.isEmpty() }
        val syntaxErrors = listOfNotNull(source, mapping.target).flatMap(::invalidPath)
        // The other rules compile the paths again, so they only run on valid ones.
        val targetErrors =
            if (syntaxErrors.isEmpty() && !namesAField(mapping.target))
                listOf(ValidationError.of(ErrorCode.TARGET_OUTSIDE_OBJECT, mapping.target))
            else emptyList()
        if (source == null) return syntaxErrors + targetErrors + missingValue(mapping)
        if (mapping.constant != null)
            return syntaxErrors + ValidationError.of(ErrorCode.CONSTANT_WITH_SOURCE, mapping.target)
        if (syntaxErrors.isNotEmpty()) return syntaxErrors

        return targetErrors +
            targetNotWritable(mapping.target) +
            validateWildcardRules(source, mapping.target)
    }

    /**
     * The output is a JSON object, so a target starts with one of its fields: `$.a`, `$['a']`. The
     * root (`$`) and list indexes (`$[0]`, `$[*]`) are outside it.
     */
    private fun namesAField(target: String): Boolean {
        val rest = target.trim().removePrefix("$")
        return !target.trim().startsWith("$") ||
            rest.startsWith(".") ||
            rest.startsWith("['") ||
            rest.startsWith("[\"")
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

        val srcWildcards = JsonPathWildcardUtil.count(source)
        val targetWildcards = JsonPathWildcardUtil.count(target)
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
    private fun missingValue(input: Mapping): List<ValidationError> =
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
}
