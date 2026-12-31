package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType

/** Numbers sent to the service keep every digit. Bodies are compared as text, to see them all. */
class DecimalPrecisionApiTest : ApiTest() {

    private val input = """{ "long": 12345678901234567.89, "huge": 1e400, "short": 2.5 }"""
    private val spec =
        """{ "mappings": [ { "source": "$.long", "target": "$.long" },
             { "source": "$.huge", "target": "$.huge" },
             { "source": "$.short", "target": "$.short",
               "operation": { "operator": "ADD", "operand": 1.00000000000000000001 } } ] }"""

    @Test
    fun `keeps every digit of the decimals in a specification sent with its input`() {
        assertExact("/api/transform", """{ "specification": $spec, "input": $input }""")
    }

    @Test
    fun `keeps every digit of the decimals in a saved specification and its input`() {
        client
            .post()
            .uri("/api/specification")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{ "name": "precise", "specification": $spec }""")
            .exchange()
            .expectStatus()
            .isCreated

        assertExact("/api/specification/precise/transform", input)
    }

    private fun assertExact(uri: String, body: String) {
        val response =
            client
                .post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus()
                .isOk
                .expectBody(String::class.java)
                .returnResult()
                .responseBody
                .orEmpty()

        listOf("12345678901234567.89", "1E+400", "3.50000000000000000001").forEach {
            assertTrue(it in response, "$it is missing from $response")
        }
    }
}
