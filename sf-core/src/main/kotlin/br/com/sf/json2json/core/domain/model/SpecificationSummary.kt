package br.com.sf.json2json.core.domain.model

data class SpecificationSummary(
    val name: String,
    val specifications: List<Specification>,
    val currentVersion: Int,
) {
    constructor(
        specifications: List<Specification>
    ) : this(
        specifications.first().name,
        specifications,
        specifications.first { it.isActive }.version ?: 0,
    )
}
