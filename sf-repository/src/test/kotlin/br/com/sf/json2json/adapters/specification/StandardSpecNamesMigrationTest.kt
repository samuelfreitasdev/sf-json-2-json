package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.adapters.specification.support.migrateStoredSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

/** Specs saved before 3.0.0 get `mappings`, `lookup` and the lookups by name. */
class StandardSpecNamesMigrationTest {

    private val json = JsonMapper()

    @Test
    fun `renames the mappings and turns the lookup table list into lookups by name`() {
        val before =
            """
            {"lookupTables": [
               {"tableName": "statuses", "tableData": {"P": "PAID", "X": null}},
               {"tableName": "units", "tableData": {"U": "UN"}}
             ],
             "preProcessors": [{"processor": "UNWRAP", "args": {"path": "$.data"}}],
             "pathMappings": [
               {"source": "$.status", "target": "$.state", "lookupTable": "statuses"},
               {"target": "$.currency", "constant": "BRL"},
               {"source": "$.price", "target": "$.total",
                "operation": {"operator": "MULTIPLY", "operandPath": "$.qty"}}
             ]}
            """
        val after =
            """
            {"lookups": {"statuses": {"P": "PAID", "X": null}, "units": {"U": "UN"}},
             "preProcessors": [{"processor": "UNWRAP", "args": {"path": "$.data"}}],
             "mappings": [
               {"source": "$.status", "target": "$.state", "lookup": "statuses"},
               {"target": "$.currency", "constant": "BRL"},
               {"source": "$.price", "target": "$.total",
                "operation": {"operator": "MULTIPLY", "operandPath": "$.qty"}}
             ]}
            """

        val stored = migrateStoredSpec(before, from = "3", to = "4")

        assertEquals(json.readTree(after), json.readTree(stored))
    }

    @Test
    fun `leaves a spec without lookups with only its mappings`() {
        val stored =
            migrateStoredSpec(
                """{"pathMappings": [{"source": "$.a", "target": "$.b"}]}""",
                from = "3",
                to = "4",
            )

        assertEquals(
            json.readTree("""{"mappings": [{"source": "$.a", "target": "$.b"}]}"""),
            json.readTree(stored),
        )
    }
}
