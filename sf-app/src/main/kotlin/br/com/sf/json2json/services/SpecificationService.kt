package br.com.sf.json2json.services

import br.com.sf.json2json.core.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import org.springframework.stereotype.Service

@Service
class SpecificationService(private val specificationPort: SpecificationPort) {

    suspend fun findAll(query: String = "", offset: Int = 0, limit: Int = 25): List<Specification> =
        specificationPort.findAll(query, offset, limit)

    suspend fun count(query: String = ""): Long = specificationPort.count(query)

    suspend fun getByName(name: String): SpecificationSummary =
        specificationPort.findSummaryByName(name) ?: throw SpecificationNotFoundException(name)

    suspend fun create(specification: Specification): Specification =
        specificationPort.create(specification)

    suspend fun update(specification: Specification): Int = specificationPort.update(specification)

    suspend fun deleteByName(name: String) = specificationPort.deleteByName(name)
}
