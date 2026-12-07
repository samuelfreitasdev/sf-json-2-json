package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.transformer.model.TransformationModel
import java.time.LocalDateTime
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table

@Table("specification")
data class SpecificationEntity(
    @Id val id: Long? = null,
    val name: String,
    val specification: TransformationModel,
    val description: String? = null,
    @CreatedDate @Column("created_at") val createdAt: LocalDateTime? = null,
    val version: Int,
    @Column("is_active") val isActive: Boolean = true,
) {
    constructor(
        specification: Specification
    ) : this(
        name = specification.name,
        specification = specification.specification,
        description = specification.description,
        version = specification.version,
        isActive = true,
    )

    fun toSpecification() =
        Specification(
            name = name,
            specification = specification,
            description = description,
            createdAt = createdAt,
            version = version,
            isActive = isActive,
        )
}
