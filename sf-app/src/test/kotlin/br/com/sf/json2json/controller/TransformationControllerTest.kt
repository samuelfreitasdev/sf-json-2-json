package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType

class TransformationControllerTest : ApiTest() {

    private val renameSpec = """{ "mappings": [ { "source": "$.a", "target": "$.b" } ] }"""

    @Test
    fun `transforms an input with a specification sent in the request`() {
        transform("""{ "specification": $renameSpec, "input": { "a": 1 } }""")
            .expectStatus()
            .isOk
            .expectBody()
            .json("""{ "b": 1 }""", true)
    }

    @Test
    fun `indents the response only when asked to`() {
        val body = """{ "specification": $renameSpec, "input": { "a": 1 } }"""
        transform(body).expectBody(String::class.java).isEqualTo("""{"b":1}""")

        client
            .post()
            .uri("/api/transform?compact=false")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body)
            .exchange()
            .expectHeader()
            .contentType(MediaType.APPLICATION_JSON)
            .expectBody(String::class.java)
            .value { assertTrue("\n  \"b\" : 1" in it!!, it) }
    }

    @Test
    fun `tells how long the engine took in the Server-Timing header of a draft run`() {
        val body = """{ "specification": $renameSpec, "input": { "a": 1 } }"""

        listOf("/api/transform", "/api/transform/trace").forEach { uri ->
            client
                .post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus()
                .isOk
                .expectHeader()
                .value("Server-Timing") { assertTrue(ENGINE_TIME.matches(it), "$uri: $it") }
        }
    }

    @Test
    fun `transforms an input whose root is an array`() {
        val spec = """{ "mappings": [ { "source": "$[*].n", "target": "$.r[*].n" } ] }"""

        transform("""{ "specification": $spec, "input": [ { "n": 1 }, { "n": 2 } ] }""")
            .expectBody()
            .json("""{ "r": [ { "n": 1 }, { "n": 2 } ] }""", true)
    }

    @Test
    fun `transforms with the active version of a saved specification`() {
        val spec = """{ "mappings": [ { "source": "$.a", "target": "$.c" } ] }"""
        save("rename", renameSpec)
        client
            .post()
            .uri("/api/specification/rename/update")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "name": "rename", "specification": $spec }""")
            .exchange()
            .expectStatus()
            .isNoContent

        client
            .post()
            .uri("/api/specification/rename/transform")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "a": 1 }""")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .json("""{ "c": 1 }""", true)
    }

    @Test
    fun `answers not found when the saved specification does not exist`() {
        client
            .post()
            .uri("/api/specification/missing/transform")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "a": 1 }""")
            .exchange()
            .expectStatus()
            .isNotFound
    }

    @Test
    fun `explains an invalid specification as a bad request, naming the mapping at fault`() {
        val spec =
            """{ "mappings": [ { "source": "$.a", "target": "$.ok" },
                 { "source": "$.a", "target": "$.b",
                 "operation": { "operator": "FOO", "operand": 1 } } ] }"""

        transform("""{ "specification": $spec, "input": { "a": 1 } }""")
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Invalid specification")
            .jsonPath("$.detail")
            .isNotEmpty
            .jsonPath("$.errors[0].code")
            .isEqualTo("UNKNOWN_OPERATOR")
            .jsonPath("$.errors[0].description")
            .isEqualTo("Operator 'FOO' is not a recognized operator.")
            .jsonPath("$.errors[0].mapping")
            .isEqualTo(1)
    }

    @Test
    fun `rejects a specification that defines a lookup twice`() {
        val spec =
            """
            { "lookups": { "codes": { "A": 1 }, "codes": { "B": 2 } },
              "mappings": [ { "source": "$.a", "target": "$.b", "lookup": "codes" } ] }
            """

        transform("""{ "specification": $spec, "input": { "a": "A" } }""")
            .expectStatus()
            .isBadRequest
    }

    @Test
    fun `explains a mapping that fails on the input as a bad request, naming the mapping`() {
        val spec =
            """{ "mappings": [ { "source": "$.a", "target": "$.ok" },
                 { "source": "$.a", "target": "$.b",
                 "operation": { "operator": "DIVIDE", "operand": 0 } } ] }"""

        transform("""{ "specification": $spec, "input": { "a": 1 } }""")
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.title")
            .isEqualTo("Transformation failed")
            .jsonPath("$.code")
            .isEqualTo("OPERATION_FAILED")
            .jsonPath("$.mapping")
            .isEqualTo(1)
    }

    @Test
    fun `skips an aggregation over nothing instead of failing the request`() {
        val spec =
            """{ "mappings": [ { "source": "$.id", "target": "$.id" },
                 { "source": "$.sum($.items[*].price)", "target": "$.total" } ] }"""

        transform("""{ "specification": $spec, "input": { "id": 7, "items": [] } }""")
            .expectStatus()
            .isOk
            .expectBody()
            .json("""{ "id": 7 }""", true)
    }

    @Test
    fun `traces the input paths each mapping read and the output paths it wrote`() {
        val spec =
            """{ "mappings": [ { "source": "$.items[*].sku", "target": "$.lines[*].sku" },
                 { "source": "$.missing", "target": "$.gone" } ] }"""

        client
            .post()
            .uri("/api/transform/trace")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "specification": $spec, "input": { "items": [ { "sku": "A" } ] } }""")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .json(
                """{
                  "output": { "lines": [ { "sku": "A" } ] },
                  "trace": [
                    { "index": 0, "writes": [ { "sources": [ "$['items'][0]['sku']" ],
                        "target": "$['lines'][0]['sku']", "operands": [] } ] },
                    { "index": 1, "writes": [] }
                  ],
                  "input": null
                }""",
                true,
            )
    }

    @Test
    fun `traces the input the pre-processors returned, where the input paths point`() {
        val spec =
            """{ "preProcessors": [ { "processor": "UNWRAP", "args": { "path": "$.data" } } ],
                 "mappings": [ { "source": "$.id", "target": "$.number" } ] }"""

        client
            .post()
            .uri("/api/transform/trace")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "specification": $spec, "input": { "data": { "id": 7 } } }""")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .json(
                """{
                  "output": { "number": 7 },
                  "trace": [ { "index": 0, "writes": [ { "sources": [ "$['id']" ],
                      "target": "$['number']", "operands": [] } ] } ],
                  "input": { "id": 7 }
                }""",
                true,
            )
    }

    private companion object {
        val ENGINE_TIME = Regex("""transform;dur=\d+\.\d{3}""")
    }

    private fun transform(body: String) =
        client
            .post()
            .uri("/api/transform")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body)
            .exchange()

    private fun save(name: String, spec: String) =
        client
            .post()
            .uri("/api/specification")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "name": "$name", "specification": $spec }""")
            .exchange()
            .expectStatus()
            .isCreated
}
