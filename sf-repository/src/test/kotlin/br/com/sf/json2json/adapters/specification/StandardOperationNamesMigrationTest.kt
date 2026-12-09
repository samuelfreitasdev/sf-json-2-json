package br.com.sf.json2json.adapters.specification

import java.sql.DriverManager
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.testcontainers.postgresql.PostgreSQLContainer
import tools.jackson.databind.json.JsonMapper

/** Specs saved before 1.1.0 are rewritten to the new field and operator names. */
class StandardOperationNamesMigrationTest {

    @Test
    fun `rewrites constants, operations and operator names of the stored specs`() {
        PostgreSQLContainer("postgres:alpine").use { postgres ->
            postgres.start()
            fun flyway(target: String) =
                Flyway.configure()
                    .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
                    .locations("classpath:db/migration")
                    .target(target)
                    .load()
            flyway("2").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password)
                .use { connection ->
                    connection
                        .prepareStatement(
                            "INSERT INTO SPECIFICATION (NAME, SPECIFICATION, CREATED_AT, VERSION, " +
                                "IS_ACTIVE) VALUES ('orders', ?::JSON, NOW(), 1, TRUE)",
                        )
                        .apply { setString(1, BEFORE) }
                        .executeUpdate()

                    flyway("latest").migrate()

                    val stored =
                        connection
                            .createStatement()
                            .executeQuery(
                                "SELECT SPECIFICATION FROM SPECIFICATION",
                            )
                    stored.next()
                    val json = JsonMapper()
                    assertEquals(json.readTree(AFTER), json.readTree(stored.getString(1)))
                }
        }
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
