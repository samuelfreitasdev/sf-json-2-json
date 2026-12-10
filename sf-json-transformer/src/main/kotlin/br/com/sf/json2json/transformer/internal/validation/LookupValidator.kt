package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.SpecRule
import br.com.sf.json2json.transformer.ValidationError

/** Lookup names are identifiers, and every lookup a mapping names exists. */
internal class LookupValidator : SpecRule {

    override fun validate(spec: MappingSpec): List<ValidationError> =
        spec.lookups.keys.flatMap(::nameErrors) +
            spec.mappings.withIndex().mapNotNull { (index, mapping) ->
                mapping.lookup
                    ?.takeIf { spec.lookups[it] == null }
                    ?.let { ValidationError.of(ErrorCode.UNKNOWN_LOOKUP, it).copy(mapping = index) }
            }

    private fun nameErrors(name: String): List<ValidationError> =
        listOfNotNull(
            ValidationError.of(ErrorCode.INVALID_LOOKUP_NAME, name).takeUnless {
                VALID_NAME.matches(name)
            },
            ValidationError.of(ErrorCode.LOOKUP_NAME_TOO_LONG, name, MAX_NAME_LENGTH).takeIf {
                name.length > MAX_NAME_LENGTH
            },
        )

    private companion object {
        val VALID_NAME = Regex("^[a-zA-Z][a-zA-Z0-9_]*$")
        const val MAX_NAME_LENGTH = 255
    }
}
