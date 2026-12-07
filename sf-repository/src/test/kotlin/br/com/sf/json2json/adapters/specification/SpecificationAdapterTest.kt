package br.com.sf.json2json.adapters.specification

import br.com.sf.json2json.adapters.specification.support.RepositoryTest
import br.com.sf.json2json.core.transformer.model.LookupTable
import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.domain.exception.SpecificationAlreadyExistsException
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.domain.model.Specification
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

class SpecificationAdapterTest : RepositoryTest() {

    @Autowired private lateinit var adapter: SpecificationAdapter
    @Autowired private lateinit var repository: SpecificationRepository

    @BeforeEach fun cleanTable() = runBlocking { repository.deleteAll() }

    @Test
    fun `stores a new specification as active version 1 with its model and description`() =
        runBlocking {
            val model =
                TransformationModel(
                    lookupTables =
                        listOf(LookupTable("codes", mapOf("1" to true, "2" to listOf(3)))),
                    pathMappings =
                        listOf(
                            PathMapping(source = "$.a", target = "$.b", lookupTable = "codes"),
                            PathMapping(
                                target = "$.c",
                                additionalTransform = SourceTransform(constantSourceValue = 10),
                            ),
                        ),
                )

            adapter.create(spec("orders", model, description = "Orders feed"))

            val stored = adapter.findActiveByName("orders")
            assertNotNull(stored)
            assertEquals(1, stored!!.version)
            assertEquals(model, stored.specification)
            assertEquals("Orders feed", stored.description)
            assertNotNull(stored.createdAt)
        }

    @Test
    fun `rejects a second specification with a name already in use`() = runBlocking {
        adapter.create(spec("orders"))

        assertThrows<SpecificationAlreadyExistsException> { adapter.create(spec("orders")) }
        Unit
    }

    @Test
    fun `an update saves a new active version and keeps the older ones newest first`() =
        runBlocking {
            adapter.create(spec("orders"))

            assertEquals(2, adapter.update(spec("orders", mapping("$.v2"))))
            assertEquals(3, adapter.update(spec("orders", mapping("$.v3"))))

            val summary = adapter.findSummaryByName("orders")!!
            assertEquals(listOf(3, 2, 1), summary.specifications.map { it.version })
            assertEquals(listOf(true, false, false), summary.specifications.map { it.isActive })
            assertEquals(3, summary.currentVersion)
            assertEquals(mapping("$.v3"), adapter.findActiveByName("orders")!!.specification)
        }

    @Test
    fun `updating a specification that does not exist fails`() = runBlocking {
        assertThrows<SpecificationNotFoundException> { adapter.update(spec("missing")) }
        Unit
    }

    @Test
    fun `lists active specifications whose name contains the query, ignoring case, by name`() =
        runBlocking {
            listOf("Invoices", "orders", "order-lines", "customers").forEach {
                adapter.create(spec(it))
            }
            adapter.update(spec("orders"))

            assertEquals(listOf("order-lines", "orders"), adapter.findAll("ORDER").map { it.name })
            assertEquals(2, adapter.count("ORDER"))
            assertEquals(4, adapter.count())
        }

    @Test
    fun `pages the list with offset and limit`() = runBlocking {
        listOf("a", "b", "c", "d", "e").forEach { adapter.create(spec(it)) }

        assertEquals(listOf("c", "d"), adapter.findAll(offset = 2, limit = 2).map { it.name })
    }

    @Test
    fun `deleting a specification removes every version`() = runBlocking {
        adapter.create(spec("orders"))
        adapter.update(spec("orders"))

        adapter.deleteByName("orders")

        assertNull(adapter.findSummaryByName("orders"))
        assertNull(adapter.findActiveByName("orders"))
    }

    @Test
    fun `deleting a specification that does not exist fails`() = runBlocking {
        assertThrows<SpecificationNotFoundException> { adapter.deleteByName("missing") }
        Unit
    }

    private fun mapping(target: String) =
        TransformationModel(pathMappings = listOf(PathMapping(source = "$.a", target = target)))

    private fun spec(
        name: String,
        model: TransformationModel = mapping("$.b"),
        description: String? = null,
    ) = Specification(name = name, specification = model, description = description)
}
