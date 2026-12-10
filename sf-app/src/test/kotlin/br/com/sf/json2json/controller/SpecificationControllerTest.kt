package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import java.time.Duration
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType

class SpecificationControllerTest : ApiTest() {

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
            .jsonPath("$.specifications[0].specification.mappings[0].target")
            .isEqualTo("$.b")
    }

    @Test
    fun `sends the save time as a UTC instant, whatever the server's time zone`() {
        create("demo", "first").expectStatus().isCreated

        client
            .get()
            .uri("$API/demo")
            .exchange()
            .expectBody()
            .jsonPath("$.specifications[0].createdAt")
            .value(String::class.java) { createdAt ->
                assertTrue(createdAt.endsWith("Z"), "createdAt has no zone: $createdAt")
                val age = Duration.between(Instant.parse(createdAt), Instant.now())
                assertTrue(age.abs() < Duration.ofMinutes(1), "createdAt is $age away from now")
            }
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

    @Test
    fun `rejects an invalid specification on create and saves nothing`() {
        create("demo", "bad", SPEC_NOT_READABLE)
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Invalid specification")
            .jsonPath("$.detail")
            .isEqualTo("UNKNOWN_OPERATOR: Operator 'POW' is not a recognized operator.")

        client.get().uri("$API/demo").exchange().expectStatus().isNotFound
    }

    @Test
    fun `rejects an invalid update and keeps the active version`() {
        create("demo", "v1").expectStatus().isCreated

        update("demo", "bad", SPEC_NOT_READABLE).expectStatus().isBadRequest

        client
            .get()
            .uri("$API/demo")
            .exchange()
            .expectBody()
            .jsonPath("$.currentVersion")
            .isEqualTo(1)
    }

    private fun create(name: String, description: String, spec: String = VALID_SPEC) =
        client
            .post()
            .uri(API)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body(name, description, spec))
            .exchange()

    private fun update(name: String, description: String, spec: String = VALID_SPEC) =
        client
            .post()
            .uri("$API/$name/update")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body(name, description, spec))
            .exchange()

    private fun body(name: String, description: String, spec: String) =
        """
        {
          "name": "$name",
          "description": "$description",
          "specification": $spec
        }
        """
            .trimIndent()

    companion object {
        private const val API = "/api/specification"
        private const val VALID_SPEC =
            """{ "mappings": [ { "source": "$.a", "target": "$.b" } ] }"""
        private const val SPEC_NOT_READABLE =
            """{ "mappings": [ { "source": "$.a", "target": "$.b",
                 "operation": { "operator": "POW", "operand": 2 } } ] }"""
    }
}
