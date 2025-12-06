package br.com.sf.json2json.app.controller

import br.com.sf.json2json.app.services.SpecificationService
import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/specification")
class SpecificationController(private val specificationService: SpecificationService) {

    @GetMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun index(
        @RequestParam("page", defaultValue = "0") page: Int,
        @RequestParam("size", defaultValue = "25") size: Int,
        @RequestParam("q", defaultValue = "") q: String,
    ): Page<Specification> {

        val count = specificationService.count(q).single()

        val values = specificationService.findAll(q, page * size, size).toList()

        return PageImpl(values, PageRequest.of(page, size), count)
    }

    @GetMapping("/{name}", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun show(
        @PathVariable name: String,
    ): ResponseEntity<SpecificationSummary> {
        return specificationService.getByName(name).map { ResponseEntity.ofNullable(it) }.single()
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun create(
        @RequestBody specification: Specification,
    ): ResponseEntity<Specification> {
        return specificationService
            .create(specification)
            .map { ResponseEntity(it, HttpStatus.CREATED) }
            .single()
    }

    @PutMapping("/{id}/update", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun update(
        @PathVariable id: Long,
        @RequestBody specification: Specification,
    ): ResponseEntity<Void> {
        return specificationService.update(specification).single().let {
            ResponseEntity.noContent().build()
        }
    }

    @DeleteMapping("/{name}", produces = [MediaType.APPLICATION_JSON_VALUE])
    suspend fun remove(@PathVariable name: String): ResponseEntity<Void> {
        return specificationService.deleteByName(name).let { ResponseEntity.noContent().build() }
    }
}
