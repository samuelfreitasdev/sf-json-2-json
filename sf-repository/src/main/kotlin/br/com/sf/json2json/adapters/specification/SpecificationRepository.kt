package br.com.sf.json2json.adapters.specification

import org.springframework.data.domain.Pageable
import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import org.springframework.stereotype.Repository

@Repository
interface SpecificationRepository : CoroutineCrudRepository<SpecificationEntity, Long> {

    suspend fun findAllByName(name: String, page: Pageable): List<SpecificationEntity>

    suspend fun countByNameLike(name: String): Long

    suspend fun findByNameAndIsActiveTrue(name: String): SpecificationEntity

    @Modifying
    @Query("UPDATE SpecificationEntity SET isActive = false WHERE name = :name")
    suspend fun updateDisabledByName(name: String): List<Int>

    suspend fun deleteAllByName(name: String)

    suspend fun findByName(name: String): List<SpecificationEntity>
}
