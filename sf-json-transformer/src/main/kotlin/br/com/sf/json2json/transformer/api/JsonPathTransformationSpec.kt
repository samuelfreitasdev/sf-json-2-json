package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.components.services.CompiledMapping
import br.com.sf.json2json.transformer.api.components.validation.spec.SpecRule
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * A parsed spec, made by [JsonPathTransformationProvider.spec]: the [TransformationModel] and the
 * checks it has to pass (paths, operators and lookup tables).
 */
class JsonPathTransformationSpec
internal constructor(
    private val spec: TransformationModel,
    private val rules: List<SpecRule> = SpecRule.builtIn,
) : TransformationSpec {

    /** The mappings in the order they run; read only once [validate] found no error. */
    internal val runOrder: List<CompiledMapping> by lazy {
        CompiledMapping.inRunOrder(spec.pathMappings)
    }

    /** The parsed model. */
    override fun get(): TransformationModel = spec

    /** Every problem found in the spec, rule by rule; empty when it is valid. */
    override fun validate(): List<ValidationError> = rules.flatMap { it.validate(spec) }
}
