package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component

@Component
class SpecificationAdapter(private val specificationRepository: SpecificationRepository) :
    SpecificationPort {

    override suspend fun findAll(query: String, offset: Int, limit: Int): List<Specification> {
        val page = Pageable.ofSize(limit).withPage(offset / limit)
        return specificationRepository.findAllByName(query, page).map { it.toSpecification() }
    }

    override suspend fun count(query: String): Long {
        return specificationRepository.countByNameLike(query)
    }

    override suspend fun findActiveByName(name: String): Specification {
        return specificationRepository.findByNameAndIsActiveTrue(name).toSpecification()
    }

    override suspend fun findSummaryByName(name: String): SpecificationSummary {
        return specificationRepository
            .findByName(name)
            .map { it.toSpecification() }
            .let { SpecificationSummary(it) }
    }

    override suspend fun create(specification: Specification): Specification {
        return specificationRepository.save(SpecificationEntity(specification)).toSpecification()
    }

    override suspend fun deleteByName(name: String) {
        specificationRepository.deleteAllByName(name)
    }

    override suspend fun update(specification: Specification): Int {
        val currentVersion =
            specificationRepository.findByNameAndIsActiveTrue(specification.name).version
        specificationRepository.updateDisabledByName(specification.name)
        return specificationRepository
            .save(SpecificationEntity(specification.copy(version = currentVersion.plus(1))))
            .version
    }
}
