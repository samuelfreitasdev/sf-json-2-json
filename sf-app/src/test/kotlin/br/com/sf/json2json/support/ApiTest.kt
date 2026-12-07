package br.com.sf.json2json.support

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.postgresql.PostgreSQLContainer

/**
 * Boots the app against a PostgreSQL container and exposes a [WebTestClient] bound to it. The
 * container is started once for the whole run, because Spring caches the context (and its database
 * URL) across test classes.
 */
@SpringBootTest(properties = ["spring.docker.compose.enabled=false"])
abstract class ApiTest {

    @Autowired private lateinit var context: ApplicationContext

    protected val client: WebTestClient by lazy {
        WebTestClient.bindToApplicationContext(context).build()
    }

    companion object {
        private val postgres = PostgreSQLContainer("postgres:alpine").apply { start() }

        @DynamicPropertySource
        @JvmStatic
        fun databaseProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.r2dbc.url") {
                "r2dbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/${postgres.databaseName}"
            }
            registry.add("spring.r2dbc.username", postgres::getUsername)
            registry.add("spring.r2dbc.password", postgres::getPassword)
            registry.add("spring.flyway.url", postgres::getJdbcUrl)
            registry.add("spring.flyway.user", postgres::getUsername)
            registry.add("spring.flyway.password", postgres::getPassword)
        }
    }
}
