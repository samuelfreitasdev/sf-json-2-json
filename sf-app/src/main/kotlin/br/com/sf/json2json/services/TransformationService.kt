package br.com.sf.json2json.services

import br.com.sf.json2json.core.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.core.domain.ports.repo.SpecificationPort
import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TransformationModel
import org.springframework.stereotype.Service

@Service
class TransformationService(
    private val specificationPort: SpecificationPort,
    private val transformer: EntityTransformerApi,
) {

    /** Transforms [input] with the active version of the specification called [name]. */
    suspend fun transform(name: String, input: Any): Map<String, Any?> {
        val specification =
            specificationPort.findActiveByName(name) ?: throw SpecificationNotFoundException(name)
        return transformer.transform(input, specification.specification)
    }

    /** Transforms [input] with a specification that does not need to be saved. */
    fun transform(spec: TransformationModel, input: Any): Map<String, Any?> =
        transformer.transform(input, spec)

    /** Like [transform], plus the input paths each mapping read and the output paths it wrote. */
    fun trace(spec: TransformationModel, input: Any): TracedTransformation =
        transformer.trace(input, spec)
}
