package br.com.sf.json2json.controller

import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.services.TransformationService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class TransformationController(private val transformationService: TransformationService) {

    /** Runs the active version of a saved specification over the request body. */
    @PostMapping(
        "/api/specification/{name}/transform",
        produces = [MediaType.APPLICATION_JSON_VALUE],
    )
    suspend fun transformWithSaved(
        @PathVariable name: String,
        @RequestBody input: Any,
    ): Map<String, Any?> = transformationService.transform(name, input)

    /** Runs a specification sent with its input, without saving it: used to try a draft. */
    @PostMapping("/api/transform", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun transform(@RequestBody request: TransformRequest): Map<String, Any?> =
        transformationService.transform(request.specification, request.input)

    data class TransformRequest(val specification: TransformationModel, val input: Any)
}
