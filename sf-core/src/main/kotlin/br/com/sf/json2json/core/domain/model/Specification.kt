package br.com.sf.json2json.core.domain.model

import br.com.sf.json2json.core.transformer.model.TransformationModel
import java.time.ZonedDateTime

data class Specification(
    val name: String,
    val specification: TransformationModel,
    val createdAt: ZonedDateTime? = null,
    val version: Int? = null,
    val isActive: Boolean = true,
)
