package br.com.sf.json2json.adapters.database

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.reactive.asFlow
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
open class SpecificationAdapter(private val specificationRepository: SpecificationRepository) :
    SpecificationPort {

    override fun findAll(query: String, offset: Int, limit: Int): Flow<Specification> {
        val page = Pageable.ofSize(limit).withPage(offset / limit)
        return specificationRepository
            .findAllByName(query, page)
            .map { it.toSpecification() }
            .asFlow()
    }

    override suspend fun count(query: String): Flow<Long> {
        return specificationRepository.countByNameLike(query).asFlow()
    }

    override suspend fun getByName(name: String): Flow<SpecificationSummary> {
        return flow {
            specificationRepository
                .findByName(name)
                .map { it.toSpecification() }
                .toList()
                .let { SpecificationSummary(it) }
        }
    }

    override suspend fun create(specification: Specification): Flow<Specification> {
        return specificationRepository
            .save(SpecificationEntity(specification))
            .map { it.toSpecification() }
            .asFlow()
    }

    override suspend fun deleteByName(name: String) {
        specificationRepository.deleteAllByName(name)
    }

    @Transactional
    override suspend fun update(specification: Specification): Flow<Int> {
        val disabled = specificationRepository.updateDisabledByName(specification.name)
        return specificationRepository
            .findByNameAndIsActiveTrue(specification.name)
            .mapNotNull { it.version }
            .flatMap { version ->
                specificationRepository.save(
                    SpecificationEntity(specification.copy(version = version?.plus(1)))
                )
            }
            .then(disabled)
            .asFlow()
    }
}
