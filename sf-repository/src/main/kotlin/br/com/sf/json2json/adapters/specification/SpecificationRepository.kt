package br.com.sf.json2json.adapters.specification

import kotlinx.coroutines.flow.Flow
import org.springframework.data.domain.Pageable
import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import org.springframework.stereotype.Repository

@Repository
interface SpecificationRepository : CoroutineCrudRepository<SpecificationEntity, Long> {

    fun findByNameContainingIgnoreCaseAndIsActiveTrueOrderByName(
        name: String,
        page: Pageable,
    ): Flow<SpecificationEntity>

    suspend fun countByNameContainingIgnoreCaseAndIsActiveTrue(name: String): Long

    suspend fun findByNameAndIsActiveTrue(name: String): SpecificationEntity?

    fun findByNameOrderByVersionDesc(name: String): Flow<SpecificationEntity>

    @Modifying
    @Query("UPDATE specification SET is_active = false WHERE name = :name AND is_active")
    suspend fun deactivateByName(name: String): Int

    @Modifying
    @Query("DELETE FROM specification WHERE name = :name")
    suspend fun deleteAllByName(name: String): Int
}
