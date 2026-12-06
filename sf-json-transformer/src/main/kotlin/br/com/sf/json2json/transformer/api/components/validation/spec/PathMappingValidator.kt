package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.api.components.validation.JsonPathUtil
import br.com.sf.json2json.transformer.api.components.validation.JsonPathWildcardUtil
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError
import com.jayway.jsonpath.InvalidPathException
import com.jayway.jsonpath.JsonPath

/** This class is responsible only for validating PathMapping objects. */
class PathMappingValidator : SpecValidationRule<PathMapping> {

    override fun validate(input: PathMapping): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        // Validate target is not null

        // Skip further validation if source is null or empty (allowed for additional transforms)
        if (input.source.isNullOrEmpty()) {
            return errors
        }

        errors.addAll(validateJsonPathSyntax(input.source!!, input.target))
        errors.addAll(validateWildcardRules(input.source!!, input.target))

        return errors
    }

    private fun validateJsonPathSyntax(source: String, target: String): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        // Validate source path
        try {
            val compiledSrc = JsonPath.compile(source)
            val compiledTgt = JsonPath.compile(target)

            errors.addAll(validatePathDefiniteness(compiledSrc, compiledTgt, target))
        } catch (e: InvalidPathException) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_JSON_PATH,
                    source,
                    e.message,
                )
            )
        }

        // Validate target path
        try {
            JsonPath.compile(target)
        } catch (e: InvalidPathException) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_JSON_PATH,
                    target,
                    e.message,
                )
            )
        }

        return errors
    }

    private fun validatePathDefiniteness(
        compiledSrc: JsonPath,
        compiledTgt: JsonPath,
        target: String,
    ): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        //        try {
        val isTargetArrayWildCard = JsonPathWildcardUtil.isArrayWildCard(target, false)

        // Check if target path is neither definite nor wildcard array
        if (
            !JsonPathUtil.isFunctionPath(compiledSrc) &&
                !compiledTgt.isDefinite &&
                !isTargetArrayWildCard
        ) {
            errors.add(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.PATH_NEITHER_DEFINITE_NOR_WILDCARD_ARRAY,
                    target,
                )
            )
        }
        //        } catch (_: UnsupportedWildcardPathException) {
        //            errors.add(
        //                JsonPathTransformerValidationError(
        //                    JsonPathTransformerValidationError.UNSUPPORTED_WILDCARD_PATH,
        //                    target
        //                )
        //            )
        //        }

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
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.TARGET_HAS_MORE_WILDCARDS,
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
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_WILDCARD_ARRAY_MAPPING,
                    source,
                    isSrcArrayWildCard,
                    target,
                    isTargetArrayWildCard,
                )
            )
        }
        //        } catch (_: UnsupportedWildcardPathException) {
        //            errors.add(
        //                JsonPathTransformerValidationError(
        //                    JsonPathTransformerValidationError.UNSUPPORTED_WILDCARD_PATH,
        //                    source
        //                )
        //            )
        //        }

        return errors
    }

    private fun isIndefinite(path: String): Boolean =
        runCatching { !JsonPath.compile(path).isDefinite }.getOrDefault(false)

    private fun countWildcards(path: String): Int =
        WILDCARD.findAll(path.replace("\\s".toRegex(), "")).count()

    private companion object {
        val WILDCARD = Regex("""\[\*]""")
    }
}
