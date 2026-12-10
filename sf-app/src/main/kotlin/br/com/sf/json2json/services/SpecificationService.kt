package br.com.sf.json2json.services

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.domain.exception.InvalidSpecificationNameException
import br.com.sf.json2json.domain.exception.SpecificationNames
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.domain.model.Specification
import br.com.sf.json2json.domain.model.SpecificationSummary
import br.com.sf.json2json.domain.ports.SpecificationPort
import org.springframework.stereotype.Service

@Service
class SpecificationService(
    private val specificationPort: SpecificationPort,
    private val transformer: EntityTransformerApi,
) {

    suspend fun findAll(query: String = "", offset: Int = 0, limit: Int = 25): List<Specification> =
        specificationPort.findAll(query, offset, limit)

    suspend fun count(query: String = ""): Long = specificationPort.count(query)

    suspend fun getByName(name: String): SpecificationSummary =
        specificationPort.findSummaryByName(name) ?: throw SpecificationNotFoundException(name)

    /** Saves [specification] as version 1; an invalid spec is rejected before anything is saved. */
    suspend fun create(specification: Specification): Specification {
        if (!SpecificationNames.isValid(specification.name))
            throw InvalidSpecificationNameException(specification.name)
        transformer.validate(specification.specification)
        return specificationPort.create(specification)
    }

    /** Saves [specification] as the next active version, if it is valid. */
    suspend fun update(specification: Specification): Int {
        transformer.validate(specification.specification)
        return specificationPort.update(specification)
    }

    suspend fun deleteByName(name: String) = specificationPort.deleteByName(name)
}
