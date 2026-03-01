package br.com.sf.json2json.core.domain.ports.repo

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary

interface SpecificationPort {
    suspend fun findAll(query: String = "", offset: Int = 0, limit: Int = 25): List<Specification>

    suspend fun findActiveByName(name: String): Specification

    suspend fun findSummaryByName(name: String): SpecificationSummary

    suspend fun count(query: String = ""): Long

    suspend fun create(specification: Specification): Specification

    suspend fun deleteByName(name: String)

    suspend fun update(specification: Specification): Int
}
