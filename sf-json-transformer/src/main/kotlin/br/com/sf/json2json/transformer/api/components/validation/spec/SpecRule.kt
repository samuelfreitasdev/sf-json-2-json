package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/** A check on a whole spec. The spec runs every rule and reports all of their errors together. */
internal fun interface SpecRule {
    fun validate(spec: TransformationModel): List<ValidationError>

    companion object {
        /** The library's rules, in the order their errors are reported. */
        val builtIn: List<SpecRule> =
            listOf(
                MappingRule.of(PathMappingValidator(), AdditionalTransformValidator()),
                LookupTableValidator(),
            )
    }
}

/** A check on one mapping at a time. */
internal fun interface MappingRule {
    fun validate(mapping: PathMapping): List<ValidationError>

    companion object {
        /** Runs [rules] on each mapping in turn, so a mapping's errors are reported together. */
        fun of(vararg rules: MappingRule) = SpecRule { spec ->
            spec.pathMappings.flatMap { mapping -> rules.flatMap { it.validate(mapping) } }
        }
    }
}
