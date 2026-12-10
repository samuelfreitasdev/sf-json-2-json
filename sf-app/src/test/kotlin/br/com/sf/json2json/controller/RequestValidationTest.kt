package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType

/** Requests the API refuses: each one gets a `400` problem response, never a `500`. */
class RequestValidationTest : ApiTest() {

    @Test
    fun `rejects a blank specification name, which no URL could address`() {
        create(" ")
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Invalid specification name")
    }

    @Test
    fun `rejects a specification name longer than 100 characters`() {
        create("n".repeat(101))
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Invalid specification name")
    }

    @Test
    fun `rejects a page before the first or a page size outside 1 to 100`() {
        for (query in listOf("page=-1", "size=0", "size=101")) {
            client
                .get()
                .uri("/api/specification?$query")
                .exchange()
                .expectStatus()
                .isBadRequest
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        }
    }

    @Test
    fun `rejects a specification in the format before 3_0_0 instead of answering an empty output`() {
        transform(
                """{ "specification": { "pathMappings": [ { "source": "$.a", "target": "$.b" } ] },
                     "input": { "a": 1 } }""",
            )
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
    }

    @Test
    fun `explains a target at the root of the output as an invalid specification`() {
        transform(
                """{ "specification": { "mappings": [ { "source": "$.a", "target": "$" } ] },
                     "input": { "a": { "x": 1 } } }""",
            )
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.errors[0].code")
            .isEqualTo("TARGET_OUTSIDE_OBJECT")
    }

    @Test
    fun `explains a pre-processor that removes the whole input as an invalid specification`() {
        val spec =
            """{ "preProcessors": [ { "processor": "REMOVE", "args": { "paths": ["$"] } } ],
                 "mappings": [] }"""

        transform("""{ "specification": $spec, "input": { "a": 1 } }""")
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.errors[0].code")
            .isEqualTo("INVALID_PROCESSOR_ARGS")
    }

    @Test
    fun `answers a request without an input with a problem response`() {
        transform("""{ "specification": { "mappings": [] } }""")
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
    }

    private fun create(name: String) =
        client
            .post()
            .uri("/api/specification")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "name": "$name", "specification": { "mappings": [] } }""")
            .exchange()

    private fun transform(body: String) =
        client
            .post()
            .uri("/api/transform")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body)
            .exchange()
}
