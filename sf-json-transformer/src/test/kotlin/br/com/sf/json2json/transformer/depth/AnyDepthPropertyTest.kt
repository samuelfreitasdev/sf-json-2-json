package br.com.sf.json2json.transformer.depth

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.depth.support.NestedLists
import br.com.sf.json2json.transformer.depth.support.NestedLists.All
import br.com.sf.json2json.transformer.depth.support.NestedLists.At
import io.kotest.property.PropTestConfig
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Generated trees 1 to 10 levels deep, read and filled through paths that mix wildcards and fixed
 * indexes, compared with the reference walks in [NestedLists]. A failure prints the seed and the
 * smallest case kotest could shrink it to.
 */
@DisplayName("Wildcards at any depth, on generated trees")
class AnyDepthPropertyTest {

    private val transformer = JsonEntityTransformer()
    private val config = PropTestConfig(iterations = 300)

    private fun transform(data: List<Map<String, Any?>>, mappings: List<PathMapping>) =
        transformer.transform(mapOf("data" to data), TransformationModel(pathMappings = mappings))

    private fun constant(target: String) =
        PathMapping(null, target, additionalTransform = SourceTransform(constantSourceValue = "X"))

    @Test
    fun `a constant filling a list marks exactly the elements its path reaches, in any order`() =
        runBlocking<Unit> {
            checkAll(config, NestedLists.cases()) { case ->
                val copy = NestedLists.copyIds(case.depth)
                val steps = case.listSteps
                val fill = constant(NestedLists.path("$.out", steps, "flag"))
                val expected = NestedLists.fill(transform(case.data, copy), steps, "flag", "X")

                assertEquals(expected, transform(case.data, listOf(fill) + copy), "$case, first")
                assertEquals(expected, transform(case.data, copy + fill), "$case, last")
            }
        }

    @Test
    fun `a source mixing wildcards and fixed indexes reads exactly the values it reaches`() =
        runBlocking<Unit> {
            checkAll(config, NestedLists.cases()) { generated ->
                // A source with no wildcard is a single value, which a list target rejects.
                val steps = generated.listSteps
                val found = NestedLists.read(generated.data, steps)
                val wildcards = steps.count { it == All }

                // One wildcard keeps each value at its index; more are flattened in order.
                val ids =
                    if (wildcards == 1) {
                        val byIndex = found.associate { (indexes, id) -> indexes.single() to id }
                        byIndex.keys.maxOrNull()?.let { last -> (0..last).map { byIndex[it] } }
                    } else {
                        found.map { it.second }.ifEmpty { null }
                    }
                val expected = ids?.let { mapOf("ids" to it) } ?: emptyMap()

                val mapping = PathMapping(NestedLists.path("$.data", steps, "id"), "$.ids[*]")
                assertEquals(
                    expected,
                    transform(generated.data, listOf(mapping)),
                    "depth ${steps.size}, path ${mapping.source}",
                )
            }
        }

    @Test
    fun `the generator covers deep trees, fixed indexes and missing elements`() =
        runBlocking<Unit> {
            var deep = 0
            var fixed = 0
            var missing = 0
            checkAll(config, NestedLists.cases()) { case ->
                if (case.depth >= 8) deep++
                if (case.steps.any { it is At }) fixed++
                if (NestedLists.read(case.data, case.steps).isEmpty()) missing++
            }
            assert(deep > 0 && fixed > 0 && missing > 0) {
                "deep=$deep fixed=$fixed missing=$missing"
            }
        }
}
