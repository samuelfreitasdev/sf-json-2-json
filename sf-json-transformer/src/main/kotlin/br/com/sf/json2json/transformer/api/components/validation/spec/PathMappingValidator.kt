package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.api.components.validation.JsonPathUtil
import br.com.sf.json2json.transformer.api.components.validation.JsonPathWildcardUtil
import br.com.sf.json2json.transformer.api.domain.exception.ErrorCode
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.JsonPath

/** This class is responsible only for validating PathMapping objects. */
internal class PathMappingValidator : MappingRule {

    override fun validate(mapping: PathMapping): List<ValidationError> {
        // A mapping without a source (a constant) still writes to its target.
        val source = mapping.source?.takeUnless { it.isEmpty() }
        val syntaxErrors = listOfNotNull(source, mapping.target).flatMap(::invalidPath)
        // The other rules compile the paths again, so they only run on valid ones.
        if (source == null) return syntaxErrors + missingValue(mapping)
        if (syntaxErrors.isNotEmpty()) return syntaxErrors

        return validatePathDefiniteness(
            JsonPath.compile(source),
            JsonPath.compile(mapping.target),
            mapping.target,
        ) + validateWildcardRules(source, mapping.target)
    }

    private fun validatePathDefiniteness(
        compiledSrc: JsonPath,
        compiledTgt: JsonPath,
        target: String,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        val isTargetArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(target, false)

        // Check if target path is neither definite nor wildcard array
        if (
            !JsonPathUtil.isFunctionPath(compiledSrc) &&
                !compiledTgt.isDefinite &&
                !isTargetArrayWildCard
        ) {
            errors.add(
                ValidationError.of(ErrorCode.PATH_NEITHER_DEFINITE_NOR_WILDCARD_ARRAY, target)
            )
        }

        return errors
    }

    private fun validateWildcardRules(source: String, target: String): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        //        try {
        val isSrcArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(source, true)
        val isTargetArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(target, false)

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
                )
            )
        }

        // An indefinite source without [*] (deep scan `..` or a filter) yields a flat list, which
        // can be spread into a target with exactly one wildcard.
        val isFlatListSource = !isSrcArrayWildCard && targetWildcards == 1 && isIndefinite(source)

        if (isTargetArrayWildCard && !isSrcArrayWildCard && !isFlatListSource) {
            errors.add(
                ValidationError.of(
                    ErrorCode.INVALID_WILDCARD_ARRAY_MAPPING,
                    source,
                    isSrcArrayWildCard,
                    target,
                    isTargetArrayWildCard,
                )
            )
        }

        return errors
    }

    /** Without a source, the mapping writes its constant; it has nothing to write without one. */
    private fun missingValue(input: PathMapping): List<ValidationError> =
        if (input.additionalTransform?.constantSourceValue != null) emptyList()
        else listOf(ValidationError.of(ErrorCode.NO_SOURCE_VALUE_FOR_MAPPING, input.target))

    private fun invalidPath(path: String): List<ValidationError> =
        try {
            JsonPath.compile(path)
            emptyList()
        } catch (e: RuntimeException) {
            // InvalidPathException, or IllegalArgumentException for an empty path
            listOf(ValidationError.of(ErrorCode.INVALID_JSON_PATH, path, e.message))
        }

    private fun isIndefinite(path: String): Boolean =
        runCatching { !JsonPath.compile(path).isDefinite }.getOrDefault(false)

    private fun countWildcards(path: String): Int =
        WILDCARD.findAll(path.replace("\\s".toRegex(), "")).count()

    private companion object {
        val WILDCARD = Regex("""\[\*]""")
    }
}
