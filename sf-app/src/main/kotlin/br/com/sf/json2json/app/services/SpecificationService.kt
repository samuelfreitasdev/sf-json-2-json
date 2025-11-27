package br.com.sf.json2json.app.services

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import kotlinx.coroutines.flow.Flow
import org.springframework.stereotype.Service

@Service
class SpecificationService(private val specificationPort: SpecificationPort) {

    fun findAll(
        query: String = "",
        offset: Int = 0,
        limit: Int = 25,
    ): Flow<Specification> {
        return specificationPort.findAll(query, offset, limit)
    }

    suspend fun count(query: String = ""): Flow<Long> {
        return specificationPort.count(query)
    }

    suspend fun getByName(name: String): Flow<SpecificationSummary> {
        return specificationPort.getByName(name)
    }

    suspend fun create(specification: Specification): Flow<Specification> {
        return specificationPort.create(specification)
    }

    suspend fun deleteByName(name: String) {
        specificationPort.deleteByName(name)
    }

    suspend fun update(specification: Specification): Flow<Int> {
        return specificationPort.update(specification)
    }
}
