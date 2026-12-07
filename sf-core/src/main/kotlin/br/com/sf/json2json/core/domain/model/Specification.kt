package br.com.sf.json2json.core.domain.model

import br.com.sf.json2json.core.transformer.model.TransformationModel
import java.time.LocalDateTime

data class Specification(
    val name: String,
    val specification: TransformationModel,
    val description: String? = null,
    val createdAt: LocalDateTime? = null,
    val version: Int = 1,
    val isActive: Boolean = true,
)
