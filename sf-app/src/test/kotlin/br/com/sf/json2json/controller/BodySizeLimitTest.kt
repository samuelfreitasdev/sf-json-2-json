package br.com.sf.json2json.controller

import br.com.sf.json2json.support.ApiTest
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource

/** A request body of about [kilobytes] KB for `/api/transform`. */
private fun requestOf(kilobytes: Int): String {
    val text = "x".repeat(kilobytes * 1024)
    return """{"specification":{"mappings":[{"source":"$.a","target":"$.b"}]},"input":{"a":"$text"}}"""
}

class DefaultBodySizeLimitTest : ApiTest() {

    @Test
    fun `refuses a body over 256 KB`() {
        fun post(kilobytes: Int) =
            client
                .post()
                .uri("/api/transform")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestOf(kilobytes))
                .exchange()

        post(200).expectStatus().isOk
        post(300).expectStatus().isEqualTo(HttpStatus.CONTENT_TOO_LARGE)
    }
}

@TestPropertySource(properties = ["MAX_BODY_SIZE=1MB"])
class RaisedBodySizeLimitTest : ApiTest() {

    @Test
    fun `accepts a body under the limit set in MAX_BODY_SIZE`() {
        client
            .post()
            .uri("/api/transform")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestOf(300))
            .exchange()
            .expectStatus()
            .isOk
    }
}
