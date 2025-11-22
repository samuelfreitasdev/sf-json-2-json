package br.com.sf.json2json.core.domain.ports.repo

import br.com.sf.json2json.core.domain.model.Specification
import kotlinx.coroutines.flow.Flow

interface SpecificationPort {
    fun findAll(
        query: String = "",
        offset: Int = 0,
        limit: Int = 25,
    ): Flow<Specification>

    suspend fun count(query: String = ""): Flow<Long>

    suspend fun getById(name: String): Flow<Specification?>

    suspend fun create(specification: Specification): Flow<Specification>

    suspend fun deleteByName(name: String)

    suspend fun update(specification: Specification): Flow<Int>
}
