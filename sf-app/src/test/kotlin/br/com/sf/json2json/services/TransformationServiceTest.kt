package br.com.sf.json2json.services

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.domain.model.Specification
import br.com.sf.json2json.domain.ports.SpecificationPort
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * A transformation is CPU work that can take a while on a large input, so it must not run on the
 * thread that called the service: in WebFlux, a Netty event loop thread serving other requests.
 */
class TransformationServiceTest {

    private val threads = mutableListOf<String>()

    private val transformer =
        object : EntityTransformerApi {
            override fun transform(input: Any, spec: MappingSpec): Map<String, Any?> =
                emptyMap<String, Any?>().also { threads += Thread.currentThread().name }

            override fun trace(input: Any, spec: MappingSpec): TracedTransformation =
                TracedTransformation(emptyMap(), emptyList()).also {
                    threads += Thread.currentThread().name
                }

            override fun validate(spec: MappingSpec) = Unit
        }

    private var active: Specification? =
        Specification(name = "saved", specification = MappingSpec())

    private val port =
        object : SpecificationPort by unused() {
            override suspend fun findActiveByName(name: String) = active
        }

    private var compilations = 0

    private val compiler = SpecCompiler {
        compilations++
        CompiledTransformation {
            emptyMap<String, Any?>().also { threads += Thread.currentThread().name }
        }
    }

    private val service =
        TransformationService(port, transformer, compiler, DirectPathsEngine(transformer))

    @Test
    fun `compiles a saved specification once and again only when its active version changes`() =
        runTest {
            repeat(3) { service.transform("saved", mapOf("a" to 1)) }
            assertEquals(1, compilations)

            active = active?.copy(version = 2)
            repeat(2) { service.transform("saved", mapOf("a" to 1)) }
            assertEquals(2, compilations)
        }

    @Test
    fun `compiles again a specification that was deleted and created anew`() = runTest {
        val first = active
        service.transform("saved", mapOf("a" to 1))

        active = null
        assertThrows<SpecificationNotFoundException> { service.transform("saved", mapOf("a" to 1)) }

        active = first
        service.transform("saved", mapOf("a" to 1))
        assertEquals(2, compilations)
    }

    @Test
    fun `runs draft, saved and traced transformations on a worker thread, not the caller's`() =
        runTest {
            val caller = Thread.currentThread().name

            service.transform(MappingSpec(), mapOf("a" to 1))
            service.transform("saved", mapOf("a" to 1))
            service.trace(MappingSpec(), mapOf("a" to 1))

            assertTrue(threads.size == 3 && threads.none { it == caller }, "ran on $threads")
            assertTrue(threads.all { it.startsWith("DefaultDispatcher-worker") }, "ran on $threads")
        }

    private inline fun <reified T> unused(): T =
        java.lang.reflect.Proxy.newProxyInstance(
            T::class.java.classLoader,
            arrayOf(T::class.java),
        ) { _, method, _ ->
            error("${method.name} is not used here")
        } as T
}
