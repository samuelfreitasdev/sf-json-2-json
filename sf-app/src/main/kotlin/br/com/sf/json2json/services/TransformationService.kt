package br.com.sf.json2json.services

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.domain.ports.SpecificationPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.springframework.stereotype.Service

/**
 * Runs transformations. A transformation is CPU work that can take a while on a large input, so it
 * runs on [Dispatchers.Default], never on the calling thread: in WebFlux, a Netty event loop thread
 * that serves other requests meanwhile.
 */
@Service
class TransformationService(
    private val specificationPort: SpecificationPort,
    private val transformer: EntityTransformerApi,
) {

    /** Transforms [input] with the active version of the specification called [name]. */
    suspend fun transform(name: String, input: Any): Map<String, Any?> {
        val specification =
            specificationPort.findActiveByName(name) ?: throw SpecificationNotFoundException(name)
        return withContext(Dispatchers.Default) {
            transformer.transform(input, specification.specification)
        }
    }

    /** Transforms [input] with a specification that does not need to be saved. */
    suspend fun transform(spec: MappingSpec, input: Any): Map<String, Any?> =
        withContext(Dispatchers.Default) { transformer.transform(input, spec) }

    /** Like [transform], plus the input paths each mapping read and the output paths it wrote. */
    suspend fun trace(spec: MappingSpec, input: Any): TracedTransformation =
        withContext(Dispatchers.Default) { transformer.trace(input, spec) }
}
