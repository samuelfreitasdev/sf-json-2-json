package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.adapters.specification.support.migrateStoredSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

/** Specs saved before 2.0.0 are rewritten to the new field and operator names. */
class StandardOperationNamesMigrationTest {

    @Test
    fun `rewrites constants, operations and operator names of the stored specs`() {
        val json = JsonMapper()

        val stored = migrateStoredSpec(BEFORE, from = "2", to = "3")

        assertEquals(json.readTree(AFTER), json.readTree(stored))
    }

    private companion object {
        val BEFORE =
            """
            {"lookupTables": [{"tableName": "units", "tableData": {"U": "UN"}}],
             "pathMappings": [
               {"source": "$.id", "target": "$.number"},
               {"target": "$.currency", "additionalTransform": {"constantSourceValue": "BRL"}},
               {"source": "$.price", "target": "$.total",
                "additionalTransform": {"operator": "MUL", "sourcePath": "$.qty"}},
               {"source": "$.price", "target": "$.left",
                "additionalTransform": {"operator": "LHS_SUB", "constantSourceValue": 100}},
               {"source": "$.name", "target": "$.greeting",
                "additionalTransform": {"operator": "LHS_STRING_CONCAT", "constantSourceValue": "Dear "}},
               {"source": "$.epoch", "target": "$.at", "additionalTransform": {"operator": "TO_ISO8601"}},
               {"source": "$.paid", "target": "$.unpaid", "additionalTransform": {"operator": "NOT"}}
             ]}
            """

        val AFTER =
            """
            {"lookupTables": [{"tableName": "units", "tableData": {"U": "UN"}}],
             "pathMappings": [
               {"source": "$.id", "target": "$.number"},
               {"target": "$.currency", "constant": "BRL"},
               {"source": "$.price", "target": "$.total",
                "operation": {"operator": "MULTIPLY", "operandPath": "$.qty"}},
               {"source": "$.price", "target": "$.left",
                "operation": {"operator": "SUBTRACT_FROM", "operand": 100}},
               {"source": "$.name", "target": "$.greeting",
                "operation": {"operator": "PREPEND", "operand": "Dear "}},
               {"source": "$.epoch", "target": "$.at", "operation": {"operator": "TO_ISO_8601"}},
               {"source": "$.paid", "target": "$.unpaid", "operation": {"operator": "NOT"}}
             ]}
            """
    }
}
