package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.components.validation.spec.AdditionalTransformValidator
import br.com.sf.json2json.transformer.api.components.validation.spec.LookupTableValidator
import br.com.sf.json2json.transformer.api.components.validation.spec.PathMappingValidator
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * JsonPath-based transformation specification validator.
 *
 * Validates transformation specifications that define how to transform JSON documents using
 * JsonPath expressions. The transformation spec supports:
 * - Path mappings between source and target
 * - Lookup tables for value transformations
 * - Additional transformations with operations
 * - Array wildcard mappings
 */
class JsonPathTransformationSpec
internal constructor(
    private val spec: TransformationModel,
    private val pathMappingValidator: PathMappingValidator = PathMappingValidator(),
    private val lookupTableValidator: LookupTableValidator = LookupTableValidator(),
    private val additionalTransformValidator: AdditionalTransformValidator =
        AdditionalTransformValidator(),
) : TransformationSpec {

    override fun get(): TransformationModel = spec

    override fun validate(): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        // Validate path mappings
        spec.pathMappings.forEach { mapping ->
            errors.addAll(pathMappingValidator.validate(mapping))
            errors.addAll(additionalTransformValidator.validate(mapping))
        }

        // Validate lookup tables
        errors.addAll(lookupTableValidator.validate(spec.lookupTables))

        // Validate lookup table references
        errors.addAll(lookupTableValidator.validateReferences(spec.lookupTables, spec.pathMappings))

        return errors
    }
}
