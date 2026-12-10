package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import org.junit.jupiter.api.Test

class CatalogControllerTest : ApiTest() {

    @Test
    fun `lists the operators a spec can use, with their type and whether they take an operand`() {
        client
            .get()
            .uri("/api/operators")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[?(@.name == 'ADD')].type")
            .isEqualTo("NUMBER")
            .jsonPath("$[?(@.name == 'ADD')].unary")
            .isEqualTo(false)
            .jsonPath("$[?(@.name == 'NOT')].type")
            .isEqualTo("BOOLEAN")
            .jsonPath("$[?(@.name == 'NOT')].unary")
            .isEqualTo(true)
    }

    @Test
    fun `lists the processors a spec can use`() {
        client
            .get()
            .uri("/api/processors")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[*].name")
            .isEqualTo(listOf("UNWRAP", "REMOVE", "REMOVE_NULLS"))
    }
}
