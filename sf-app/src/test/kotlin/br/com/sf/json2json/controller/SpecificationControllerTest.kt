package br.com.sf.json2json.controller

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

@SpringBootTest(properties = ["spring.docker.compose.enabled=false"])
@Testcontainers
class SpecificationControllerTest(@Autowired context: ApplicationContext) {

    private val client = WebTestClient.bindToApplicationContext(context).build()

    @BeforeEach
    fun cleanUp() {
        client.delete().uri("$API/demo").exchange()
    }

    @Test
    fun `creates a specification as version 1 with its description`() {
        create("demo", "first").expectStatus().isCreated

        client
            .get()
            .uri("$API/demo")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.currentVersion")
            .isEqualTo(1)
            .jsonPath("$.specifications[0].description")
            .isEqualTo("first")
            .jsonPath("$.specifications[0].specification.pathMappings[0].target")
            .isEqualTo("$.b")
    }

    @Test
    fun `rejects a second specification with the same name`() {
        create("demo", "first").expectStatus().isCreated

        create("demo", "again").expectStatus().isEqualTo(409)
    }

    @Test
    fun `keeps every version and activates only the newest on update`() {
        create("demo", "v1").expectStatus().isCreated
        update("demo", "v2").expectStatus().isNoContent
        update("demo", "v3").expectStatus().isNoContent

        client
            .get()
            .uri("$API/demo")
            .exchange()
            .expectBody()
            .jsonPath("$.currentVersion")
            .isEqualTo(3)
            .jsonPath("$.specifications[*].version")
            .isEqualTo(listOf(3, 2, 1))
            .jsonPath("$.specifications[*].isActive")
            .isEqualTo(listOf(true, false, false))
            .jsonPath("$.specifications[*].description")
            .isEqualTo(listOf("v3", "v2", "v1"))
    }

    @Test
    fun `lists only the active version of matching names, ignoring case`() {
        create("demo", "v1").expectStatus().isCreated
        update("demo", "v2").expectStatus().isNoContent

        client
            .get()
            .uri("$API?q=DEM")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.totalElements")
            .isEqualTo(1)
            .jsonPath("$.content[0].version")
            .isEqualTo(2)
    }

    @Test
    fun `answers not found for a missing specification`() {
        client.get().uri("$API/missing").exchange().expectStatus().isNotFound
        update("missing", "v2").expectStatus().isNotFound
        client.delete().uri("$API/missing").exchange().expectStatus().isNotFound
    }

    @Test
    fun `deletes every version of a specification`() {
        create("demo", "v1").expectStatus().isCreated
        update("demo", "v2").expectStatus().isNoContent

        client.delete().uri("$API/demo").exchange().expectStatus().isNoContent

        client.get().uri("$API/demo").exchange().expectStatus().isNotFound
    }

    private fun create(name: String, description: String) =
        client
            .post()
            .uri(API)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body(name, description))
            .exchange()

    private fun update(name: String, description: String) =
        client
            .post()
            .uri("$API/$name/update")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body(name, description))
            .exchange()

    private fun body(name: String, description: String) =
        """
        {
          "name": "$name",
          "description": "$description",
          "specification": { "pathMappings": [ { "source": "$.a", "target": "$.b" } ] }
        }
        """
            .trimIndent()

    companion object {
        private const val API = "/api/specification"

        @Container @JvmStatic val postgres = PostgreSQLContainer("postgres:alpine")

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
