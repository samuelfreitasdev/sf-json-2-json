package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.core.domain.exception.SpecificationAlreadyExistsException
import br.com.sf.json2json.core.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class SpecificationAdapter(private val repository: SpecificationRepository) : SpecificationPort {

    override suspend fun findAll(query: String, offset: Int, limit: Int): List<Specification> =
        repository
            .findByNameContainingIgnoreCaseAndIsActiveTrueOrderByName(
                query,
                PageRequest.of(offset / limit, limit),
            )
            .map { it.toSpecification() }
            .toList()

    override suspend fun count(query: String): Long =
        repository.countByNameContainingIgnoreCaseAndIsActiveTrue(query)

    override suspend fun findActiveByName(name: String): Specification? =
        repository.findByNameAndIsActiveTrue(name)?.toSpecification()

    override suspend fun findSummaryByName(name: String): SpecificationSummary? =
        repository
            .findByNameOrderByVersionDesc(name)
            .map { it.toSpecification() }
            .toList()
            .takeIf { it.isNotEmpty() }
            ?.let { SpecificationSummary(it) }

    override suspend fun create(specification: Specification): Specification =
        try {
            repository.save(SpecificationEntity(specification.copy(version = 1))).toSpecification()
        } catch (_: DuplicateKeyException) {
            throw SpecificationAlreadyExistsException(specification.name)
        }

    @Transactional
    override suspend fun update(specification: Specification): Int {
        val current =
            repository.findByNameAndIsActiveTrue(specification.name)
                ?: throw SpecificationNotFoundException(specification.name)
        repository.deactivateByName(specification.name)
        return repository
            .save(SpecificationEntity(specification.copy(version = current.version + 1)))
            .version
    }

    override suspend fun deleteByName(name: String) {
        if (repository.deleteAllByName(name) == 0) throw SpecificationNotFoundException(name)
    }
}
