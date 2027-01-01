package br.com.sf.json2json.controller

import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.services.TransformationService
import java.util.Locale
import kotlin.time.DurationUnit
import kotlin.time.measureTimedValue
import org.springframework.http.MediaType
import org.springframework.http.server.reactive.ServerHttpResponse
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.util.RawValue

@RestController
class TransformationController(
    private val transformationService: TransformationService,
    private val mapper: ObjectMapper,
) {

    /** Runs the active version of a saved specification over the request body. */
    @PostMapping(
        "/api/specification/{name}/transform",
        produces = [MediaType.APPLICATION_JSON_VALUE],
    )
    suspend fun transformWithSaved(
        @PathVariable name: String,
        @RequestBody input: Any,
    ): Map<String, Any?> = transformationService.transform(name, input)

    /**
     * Runs a specification sent with its input, without saving it: used to try a draft. The
     * `Server-Timing` header tells how long the engine took (see [timed]). The response is indented
     * only with `compact=false`.
     */
    @PostMapping("/api/transform", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun transform(
        @RequestBody request: TransformRequest,
        response: ServerHttpResponse,
        @RequestParam(defaultValue = "true") directPaths: Boolean,
        @RequestParam(defaultValue = "true") compact: Boolean,
    ): Any =
        timed(response) {
                transformationService.transform(
                    request.specification,
                    request.input,
                    directPaths,
                    response::allocated,
                )
            }
            .body(compact)

    /**
     * Like `/api/transform`, and also tells, for each mapping (by its index in `mappings`), the
     * input paths it read and the output paths it wrote: used to highlight them in a debugger.
     */
    @PostMapping("/api/transform/trace", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun trace(
        @RequestBody request: TransformRequest,
        response: ServerHttpResponse,
        @RequestParam(defaultValue = "true") directPaths: Boolean,
        @RequestParam(defaultValue = "true") compact: Boolean,
    ): Any =
        timed(response) {
                transformationService.trace(
                    request.specification,
                    request.input,
                    directPaths,
                    response::allocated,
                )
            }
            .body(compact)

    /**
     * Runs [transformation] and adds how long it took to the `Server-Timing` header, as
     * `transform;dur=<milliseconds>`: the engine's own time, without the network or the reading and
     * writing of the JSON bodies, so a client can tell them apart. Browsers show it in their
     * network tools.
     */
    private suspend inline fun <T> timed(
        response: ServerHttpResponse,
        transformation: () -> T,
    ): T {
        val (value, duration) = measureTimedValue(transformation)
        val milliseconds = duration.toDouble(DurationUnit.MILLISECONDS)
        response.headers.add(
            "Server-Timing",
            "transform;dur=%.3f".format(Locale.ROOT, milliseconds),
        )
        return value
    }

    /** The value for the codec to write, or, to indent it, its JSON written here. */
    private fun Any.body(compact: Boolean): Any =
        if (compact) this
        else RawValue(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(this))

    data class TransformRequest(val specification: MappingSpec, val input: Any)
}

/** Prototype: tells the Debugger how much memory the engine allocated for this request. */
private fun ServerHttpResponse.allocated(bytes: Long) {
    headers.add("X-Allocated-Bytes", bytes.toString())
}
