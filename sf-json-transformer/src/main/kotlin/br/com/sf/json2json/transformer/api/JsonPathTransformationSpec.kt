package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.components.services.CompiledMapping
import br.com.sf.json2json.transformer.api.components.validation.spec.AdditionalTransformValidator
import br.com.sf.json2json.transformer.api.components.validation.spec.LookupTableValidator
import br.com.sf.json2json.transformer.api.components.validation.spec.PathMappingValidator
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * A parsed spec, made by [JsonPathTransformationProvider.spec]: the [TransformationModel] and the
 * checks it has to pass (paths, operators and lookup tables).
 */
class JsonPathTransformationSpec
internal constructor(
    private val spec: TransformationModel,
    private val pathMappingValidator: PathMappingValidator = PathMappingValidator(),
    private val lookupTableValidator: LookupTableValidator = LookupTableValidator(),
    private val additionalTransformValidator: AdditionalTransformValidator =
        AdditionalTransformValidator(),
) : TransformationSpec {

    /** The mappings in the order they run; read only once [validate] found no error. */
    internal val runOrder: List<CompiledMapping> by lazy {
        CompiledMapping.inRunOrder(spec.pathMappings)
    }

    /** The parsed model. */
    override fun get(): TransformationModel = spec

    /** Every problem found in the spec; empty when it is valid. */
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
