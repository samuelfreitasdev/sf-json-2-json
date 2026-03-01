package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.core.domain.model.Specification
import br.com.sf.json2json.core.transformer.model.TransformationModel
import java.time.LocalDateTime
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Immutable
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table

@Table("specification")
@Immutable
data class SpecificationEntity(
    @Id val id: Long? = null,
    val name: String,
    val specification: TransformationModel,
    @CreatedDate @Column("created_at") val createdAt: LocalDateTime? = null,
    val version: Int,
    @Column("is_active") val isActive: Boolean = true,
) {
    constructor(
        specification: Specification
    ) : this(
        id = null,
        name = specification.name,
        specification = specification.specification,
        version = specification.version!!,
    )

    fun toSpecification() =
        Specification(
            name = this.name,
            specification = this.specification,
            createdAt = this.createdAt,
            version = this.version,
            isActive = this.isActive,
        )
}
