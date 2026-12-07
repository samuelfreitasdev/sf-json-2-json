package br.com.sf.json2json.core.domain.model

/** Every version of one specification, newest first. */
data class SpecificationSummary(
    val name: String,
    val specifications: List<Specification>,
    val currentVersion: Int,
) {
    constructor(
        specifications: List<Specification>
    ) : this(
        name = specifications.first().name,
        specifications = specifications,
        currentVersion = specifications.firstOrNull { it.isActive }?.version ?: 0,
    )
}
