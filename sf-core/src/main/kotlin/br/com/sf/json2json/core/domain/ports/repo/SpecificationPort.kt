package br.com.sf.json2json.core.domain.ports.repo

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.domain.model.SpecificationSummary

/** Stores specifications by name; each update creates a new active version. */
interface SpecificationPort {
    /** Active specifications whose name contains [query], ignoring case. */
    suspend fun findAll(query: String = "", offset: Int = 0, limit: Int = 25): List<Specification>

    suspend fun count(query: String = ""): Long

    suspend fun findActiveByName(name: String): Specification?

    /** Every version of [name], newest first, or `null` when there is none. */
    suspend fun findSummaryByName(name: String): SpecificationSummary?

    suspend fun create(specification: Specification): Specification

    /** Saves [specification] as the new active version and returns its version number. */
    suspend fun update(specification: Specification): Int

    suspend fun deleteByName(name: String)
}
