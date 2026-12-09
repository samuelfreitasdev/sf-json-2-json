package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.SpecRule
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.processor.ProcessorRegistry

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

/** The library's rules, in the order their errors are reported. */
internal fun builtInRules(
    operators: OperatorRegistry,
    processors: ProcessorRegistry,
): List<SpecRule> =
    listOf(
        MappingRule.of(PathMappingValidator(), OperationValidator(operators)),
        LookupTableValidator(),
        processorRule(processors),
    )
