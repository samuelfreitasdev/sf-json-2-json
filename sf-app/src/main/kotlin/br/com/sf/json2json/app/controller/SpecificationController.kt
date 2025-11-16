package br.com.sf.json2json.app.controller

import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/specification")
class SpecificationController() {
    // 	@GetMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun index(
    // 		@RequestParam("page", defaultValue = "0") page: Int,
    // 		@RequestParam("size", defaultValue = "25") size: Int,
    // 		@RequestParam("q", defaultValue = "") q: String,
    // 	): Page<SpecificationSummary> {
    // 		val count = repo.count(q)
    // 		val problems = repo.findAll(q, page * size, size).toList()
    // 		return PageImpl(problems, PageRequest.of(page, size), count)
    // 	}
    //
    // 	@GetMapping("/{id}", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun show(
    // 		@PathVariable id: Long,
    // 	): ResponseEntity<Specification> {
    // 		return repo.getById(id)
    // 			?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()
    // 	}
    //
    // 	@ResponseStatus(HttpStatus.CREATED)
    // 	@PostMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun create(
    // 		@RequestBody problem: Specification,
    // 	): ResponseEntity<Specification> {
    // 		return repo.create(problem)
    // 			.let {
    // 				return@let ResponseEntity(
    // 					it,
    // 					HttpStatus.CREATED,
    // 				)
    // 			}
    // 	}
    //
    // 	@PostMapping("/{id}/copy", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun copy(
    // 		@PathVariable id: Long,
    // 		@RequestBody problem: Specification,
    // 	): ResponseEntity<Void> {
    // 		return repo.create(problem)
    // 			.let { ResponseEntity.ok().build() }
    // 	}
    //
    // 	@PutMapping("/{id}/update", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun update(
    // 		@PathVariable id: Long,
    // 		@RequestBody problem: Specification,
    // 	): ResponseEntity<Void> {
    // 		return repo.update(id, problem)
    // 			.let { ResponseEntity.ok().build() }
    // 	}
    //
    // 	@DeleteMapping("/{id}", produces = [MediaType.APPLICATION_JSON_VALUE])
    // 	suspend fun remove(
    // 		@PathVariable id: Long,
    // 	): ResponseEntity<Void> {
    // 		return repo.deleteById(id)
    // 			.let { ResponseEntity.ok().build() }
    // 	}
}
