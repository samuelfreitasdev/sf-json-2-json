package br.com.sf.json2json.services

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.domain.model.Specification
import br.com.sf.json2json.domain.ports.SpecificationPort
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.concurrent.ConcurrentHashMap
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
    private val compiler: SpecCompiler,
    private val directPaths: DirectPathsEngine,
) {

    /** The active version of each saved specification that was run, compiled. */
    private val compiled = ConcurrentHashMap<String, Compiled>()

    /** Transforms [input] with the active version of the specification called [name]. */
    suspend fun transform(name: String, input: Any): Map<String, Any?> {
        val specification = specificationPort.findActiveByName(name)
        if (specification == null) {
            compiled.remove(name)
            throw SpecificationNotFoundException(name)
        }
        return withContext(Dispatchers.Default) { compiledFor(specification).run(input) }
    }

    /**
     * Transforms [input] with a specification that does not need to be saved. [direct] picks the
     * direct path reading prototype; [allocated] receives the bytes the engine allocated.
     */
    suspend fun transform(
        spec: MappingSpec,
        input: Any,
        direct: Boolean = false,
        allocated: (Long) -> Unit = {},
    ): Map<String, Any?> = measured(allocated) { engine(direct).transform(input, spec) }

    /** Like [transform], plus the input paths each mapping read and the output paths it wrote. */
    suspend fun trace(
        spec: MappingSpec,
        input: Any,
        direct: Boolean = false,
        allocated: (Long) -> Unit = {},
    ): TracedTransformation = measured(allocated) { engine(direct).trace(input, spec) }

    private fun engine(direct: Boolean) = if (direct) directPaths.transformer else transformer

    /** Runs [work] off the event loop, and tells what its thread allocated meanwhile. */
    private suspend fun <T> measured(allocated: (Long) -> Unit, work: () -> T): T =
        withContext(Dispatchers.Default) {
            val threads = ManagementFactory.getThreadMXBean() as? ThreadMXBean
            val before = threads?.currentThreadAllocatedBytes
            work().also {
                if (before != null) allocated(threads.currentThreadAllocatedBytes - before)
            }
        }

    /**
     * The compiled [specification]. The active version is read on every request, and what was
     * compiled is reused only while it is the same, so a save or a delete made by another instance
     * of the service is seen at once.
     */
    private fun compiledFor(specification: Specification): CompiledTransformation {
        val cached = compiled[specification.name]
        if (
            cached != null &&
                cached.version == specification.version &&
                cached.spec == specification.specification
        ) {
            return cached.transformation
        }
        val transformation = compiler.compile(specification.specification)
        compiled[specification.name] =
            Compiled(specification.version, specification.specification, transformation)
        return transformation
    }

    private class Compiled(
        val version: Int,
        val spec: MappingSpec,
        val transformation: CompiledTransformation,
    )
}

/** The engine with the direct path reading prototype on. */
class DirectPathsEngine(val transformer: EntityTransformerApi)
