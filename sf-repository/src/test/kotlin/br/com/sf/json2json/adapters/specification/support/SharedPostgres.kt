package br.com.sf.json2json.adapters.specification.support

import org.testcontainers.postgresql.PostgreSQLContainer

/** The PostgreSQL server of the module's tests, started once for the whole run. */
object SharedPostgres {
    val container by lazy { PostgreSQLContainer("postgres:alpine").apply { start() } }
}
