package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * A check on a whole spec. `compile` runs the library's rules and then the ones added with
 * [JsonTransformer.Builder.rule], and reports all of their errors together in a
 * `SpecValidationException`.
 *
 * ```kotlin
 * val noLookups = SpecRule { spec ->
 *     if (spec.lookupTables.isEmpty()) emptyList()
 *     else listOf(ValidationError(ErrorCode.RULE_FAILED, "Lookup tables are not allowed"))
 * }
 * ```
 */
fun interface SpecRule {
    /** The problems found in [spec]; empty when it passes. */
    fun validate(spec: TransformationModel): List<ValidationError>
}
