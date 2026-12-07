package br.com.sf.json2json.transformer.depth

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.core.transformer.model.TransformationModel
import br.com.sf.json2json.transformer.api.JsonEntityTransformer
import br.com.sf.json2json.transformer.depth.support.NestedLists
import br.com.sf.json2json.transformer.depth.support.NestedLists.All
import br.com.sf.json2json.transformer.depth.support.NestedLists.At
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory

/** The same checks on full trees of every depth from 1 to 10, two children per element. */
@DisplayName("Wildcards on full trees 1 to 10 levels deep")
class DepthSweepTest {

    private val transformer = JsonEntityTransformer()
    private val depths = 1..10

    private fun transform(data: List<Map<String, Any?>>, mappings: List<PathMapping>) =
        transformer.transform(mapOf("data" to data), TransformationModel(pathMappings = mappings))

    private fun constant(target: String) =
        PathMapping(null, target, additionalTransform = SourceTransform(constantSourceValue = "X"))

    @TestFactory
    fun `copies every element of every level to the same place`() =
        depths.map { depth ->
            dynamicTest("depth $depth") {
                val data = NestedLists.full(depth)
                assertEquals(mapOf("out" to data), transform(data, NestedLists.copyIds(depth)))
            }
        }

    @TestFactory
    fun `fills every leaf with a constant, before or after the mappings that build the tree`() =
        depths.map { depth ->
            dynamicTest("depth $depth") {
                val data = NestedLists.full(depth)
                val copy = NestedLists.copyIds(depth)
                val all = List(depth) { All }
                val fill = constant(NestedLists.path("$.out", all, "flag"))
                val expected = NestedLists.fill(transform(data, copy), all, "flag", "X")

                assertEquals(expected, transform(data, listOf(fill) + copy))
                assertEquals(expected, transform(data, copy + fill))
            }
        }

    @TestFactory
    fun `fills only the existing elements when every other level is a fixed index`() =
        depths.map { depth ->
            dynamicTest("depth $depth") {
                val data = NestedLists.full(depth)
                val copy = NestedLists.copyIds(depth)
                val steps = List(depth) { if (it % 2 == 0) All else At(1) }
                val fill = constant(NestedLists.path("$.out", steps, "flag"))

                assertEquals(
                    NestedLists.fill(transform(data, copy), steps, "flag", "X"),
                    transform(data, listOf(fill) + copy),
                )
            }
        }

    @TestFactory
    fun `creates nothing when the deepest level is a fixed index past the end of every list`() =
        // From depth 2: one level with only a fixed index is a definite target, which is created.
        (2..depths.last).map { depth ->
            dynamicTest("depth $depth") {
                val data = NestedLists.full(depth)
                val copy = NestedLists.copyIds(depth)
                val steps = List(depth - 1) { All } + At(2)
                val fill = constant(NestedLists.path("$.out", steps, "flag"))

                assertEquals(transform(data, copy), transform(data, copy + fill))
            }
        }
}
