package br.com.sf.json2json.controller

import br.com.sf.json2json.domain.model.Specification
import br.com.sf.json2json.domain.model.SpecificationSummary
import br.com.sf.json2json.services.SpecificationService
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/specification")
class SpecificationController(private val specificationService: SpecificationService) {

    @GetMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun index(
        @RequestParam("page", defaultValue = "0") page: Int,
        @RequestParam("size", defaultValue = "25") size: Int,
        @RequestParam("q", defaultValue = "") q: String,
    ): Page<Specification> {
        if (page < 0 || size !in 1..MAX_PAGE_SIZE)
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "page must be 0 or more and size between 1 and $MAX_PAGE_SIZE",
            )

        val count = specificationService.count(q)

        val values = specificationService.findAll(q, page * size, size)

        return PageImpl(values, PageRequest.of(page, size), count)
    }

    @GetMapping("/{name}", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun show(@PathVariable name: String): SpecificationSummary =
        specificationService.getByName(name)

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun create(@RequestBody specification: Specification): ResponseEntity<Specification> {
        return ResponseEntity(specificationService.create(specification), HttpStatus.CREATED)
    }

    @PostMapping("/{name}/update", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun update(
        @PathVariable name: String,
        @RequestBody specification: Specification,
    ): ResponseEntity<Void> {
        specificationService.update(specification.copy(name = name))
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{name}", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun remove(@PathVariable name: String): ResponseEntity<Void> {
        specificationService.deleteByName(name)
        return ResponseEntity.noContent().build()
    }

    private companion object {
        const val MAX_PAGE_SIZE = 100
    }
}
