package br.com.sf.json2json.adapters.specification

import org.springframework.data.domain.Pageable
import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.r2dbc.repository.R2dbcRepository
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Repository
interface SpecificationRepository : R2dbcRepository<SpecificationEntity, Long> {

    fun findAllByName(name: String, page: Pageable): Flux<SpecificationEntity>

    fun countByNameLike(name: String): Mono<Long>

    fun findByNameAndIsActiveTrue(name: String): Flux<SpecificationEntity>

    @Modifying
    @Query("UPDATE SpecificationEntity SET isActive = false WHERE name = :name")
    fun updateDisabledByName(name: String): Mono<Int>

    fun deleteAllByName(name: String): Mono<Void>

    fun findByName(name: String): Flux<SpecificationEntity>
}
