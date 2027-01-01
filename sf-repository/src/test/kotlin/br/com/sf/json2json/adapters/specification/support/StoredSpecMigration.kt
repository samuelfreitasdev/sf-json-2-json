package br.com.sf.json2json.adapters.specification.support

import java.sql.DriverManager
import java.util.concurrent.atomic.AtomicInteger
import org.flywaydb.core.Flyway

private val databases = AtomicInteger()

/**
 * Stores [spec] in a new, empty database migrated up to version [from], migrates it up to version
 * [to] and returns the stored spec.
 */
fun migrateStoredSpec(spec: String, from: String, to: String): String {
    val postgres = SharedPostgres.container
    val database = "migration_${databases.incrementAndGet()}"
    fun connect(url: String) =
        DriverManager.getConnection(url, postgres.username, postgres.password)
    connect(postgres.jdbcUrl).use { it.createStatement().execute("CREATE DATABASE $database") }
    val url = "jdbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/$database"

    fun migrate(target: String) =
        Flyway.configure()
            .dataSource(url, postgres.username, postgres.password)
            .locations("classpath:db/migration")
            .target(target)
            .load()
            .migrate()
    migrate(from)
    return connect(url).use { connection ->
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
