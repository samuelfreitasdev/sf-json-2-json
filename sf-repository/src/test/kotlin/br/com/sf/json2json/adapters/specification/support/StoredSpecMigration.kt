package br.com.sf.json2json.adapters.specification.support

import java.sql.DriverManager
import org.flywaydb.core.Flyway
import org.testcontainers.postgresql.PostgreSQLContainer

/**
 * Stores [spec] in a database migrated up to version [from], migrates it up to version [to] and
 * returns the stored spec.
 */
fun migrateStoredSpec(spec: String, from: String, to: String): String =
    PostgreSQLContainer("postgres:alpine").use { postgres ->
        postgres.start()
        fun migrate(target: String) =
            Flyway.configure()
                .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
                .locations("classpath:db/migration")
                .target(target)
                .load()
                .migrate()
        migrate(from)
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use {
            connection ->
            connection
                .prepareStatement(
                    "INSERT INTO SPECIFICATION (NAME, SPECIFICATION, CREATED_AT, VERSION, " +
                        "IS_ACTIVE) VALUES ('orders', ?::JSON, NOW(), 1, TRUE)",
                )
                .apply { setString(1, spec) }
                .executeUpdate()
            migrate(to)
            val stored =
                connection.createStatement().executeQuery("SELECT SPECIFICATION FROM SPECIFICATION")
            stored.next()
            stored.getString(1)
        }
    }
