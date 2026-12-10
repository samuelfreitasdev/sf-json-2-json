package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.transformer.SpecRule
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.processor.ProcessorRegistry

/** A check on one mapping at a time. */
internal fun interface MappingRule {
    fun validate(mapping: Mapping): List<ValidationError>

    companion object {
        /**
         * Runs [rules] on each mapping in turn, so a mapping's errors are reported together, each
         * with the index of its mapping.
         */
        fun of(vararg rules: MappingRule) = SpecRule { spec ->
            spec.mappings.flatMapIndexed { index, mapping ->
                rules.flatMap { it.validate(mapping) }.map { it.copy(mapping = index) }
            }
        }
    }
}

/** The library's rules, in the order their errors are reported. */
internal fun builtInRules(
    operators: OperatorRegistry,
    processors: ProcessorRegistry,
): List<SpecRule> =
    listOf(
        MappingRule.of(MappingValidator(), OperationValidator(operators)),
        LookupValidator(),
        processorRule(processors),
    )
