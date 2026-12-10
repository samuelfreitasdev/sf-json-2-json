package br.com.sf.json2json.core.transformer.model

/**
 * A spec: the [mappings] to run in order, and the [lookups] they may use.
 *
 * Each lookup is a table, by name, that translates source values: a value whose text is a key of
 * the table is replaced by that key's value, which can be any JSON value. A value that is not a key
 * is kept as it is. A table is nullable only so that JSON can map a code to `null` (Jackson's
 * Kotlin module rejects nulls inside a non-null nested map); a `null` table is not a lookup.
 *
 * [preProcessors] change the input before the mappings read it, and [postProcessors] change the
 * output after they write it, each in order.
 */
data class MappingSpec
@JvmOverloads
constructor(
    val lookups: Map<String, Map<String, Any?>?> = emptyMap(),
    val mappings: List<Mapping> = emptyList(),
    val preProcessors: List<ProcessorStep> = emptyList(),
    val postProcessors: List<ProcessorStep> = emptyList(),
)
