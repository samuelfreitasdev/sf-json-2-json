package br.com.sf.json2json.transformer.api.components.validation.spec

import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.transformer.api.domain.exception.JsonPathTransformerValidationError
import br.com.sf.json2json.transformer.api.domain.exception.ValidationError

/**
 * Validates lookup tables for structural integrity and reference consistency.
 *
 * This validator ensures that:
 * - All lookup tables have valid names and data
 * - No duplicate table names exist
 * - Referenced tables in mappings actually exist
 * - Table names follow naming conventions
 */
class LookupTableValidator : SpecValidationRule<List<LookupTable>> {

    companion object {
        private val VALID_TABLE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*$")
        private const val MAX_TABLE_NAME_LENGTH = 255
    }

    override fun validate(input: List<LookupTable>): List<ValidationError> {
        if (input.isEmpty()) {
            return emptyList()
        }

        return validateLookupTablesStructure(input) + validateDuplicateTableNames(input)
    }

    /**
     * Validates lookup table references in mappings against available tables.
     *
     * @param tables Available lookup tables
     * @param mappings Path mappings that may reference lookup tables
     * @return List of validation errors for invalid references
     */
    fun validateReferences(
        tables: List<LookupTable>,
        mappings: List<PathMapping>,
    ): List<ValidationError> {
        if (tables.isEmpty() || mappings.isEmpty()) {
            return emptyList()
        }

        val tableNames = tables.mapNotNull { it.tableName }.toSet()

        return mappings
            .asSequence()
            .filter { it.lookupTable != null }
            .filter { it.lookupTable !in tableNames }
            .map { mapping ->
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_LOOKUP_TABLE_REF,
                    mapping.lookupTable!!,
                )
            }
            .toList()
    }

    /** Validates the structural integrity of lookup tables. */
    private fun validateLookupTablesStructure(tables: List<LookupTable>): List<ValidationError> {
        return tables.asSequence().flatMap { table -> validateSingleTable(table) }.toList()
    }

    /** Validates a single lookup table for all structural requirements. */
    private fun validateSingleTable(table: LookupTable): Sequence<ValidationError> = sequence {
        // Validate table name presence
        if (table.tableName.isBlank()) {
            yield(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.MISSING_TABLE_NAME
                )
            )
            return@sequence // Skip further name validations if name is null/blank
        }

        val tableName = table.tableName

        // Validate table name format
        if (!VALID_TABLE_NAME_REGEX.matches(tableName)) {
            yield(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.INVALID_TABLE_NAME,
                    tableName,
                )
            )
        }

        // Validate table name length
        if (tableName.length > MAX_TABLE_NAME_LENGTH) {
            yield(
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.TABLE_NAME_TOO_LONG,
                    tableName,
                    MAX_TABLE_NAME_LENGTH,
                )
            )
        }
    }

    /** Validates that no duplicate table names exist. */
    private fun validateDuplicateTableNames(tables: List<LookupTable>): List<ValidationError> {
        val nameCountMap = tables.mapNotNull { it.tableName }.groupingBy { it }.eachCount()

        return nameCountMap
            .filterValues { count -> count > 1 }
            .keys
            .map { duplicateName ->
                JsonPathTransformerValidationError(
                    JsonPathTransformerValidationError.DUPLICATE_TABLE_NAME,
                    duplicateName,
                )
            }
    }
}
