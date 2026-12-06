package br.com.sf.json2json.transformer.deep.paths

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.api.JsonPathTransformationProvider
import br.com.sf.json2json.transformer.api.NullValuePolicy
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import br.com.sf.json2json.transformer.deep.support.find
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Object paths 5 levels deep")
class ObjectPathTest : DeepTransformationTest() {

    private val deepValue = "$.bank.meta.l1.l2.l3.l4.l5.value"

    @Test
    fun `copies a value 5 levels deep into a new 5-level target object`() {
        val result = transform(PathMapping(deepValue, "$.out.a.b.c.d.e"))

        assertEquals("deep", result.find("$.out.a.b.c.d.e"))
    }

    @Test
    fun `creates and pads intermediate arrays when the target has fixed indexes`() {
        val result = transform(PathMapping(deepValue, "$.out[0].a[1].b[0].c[2].d"))

        assertEquals("deep", result.find("$.out[0].a[1].b[0].c[2].d"))
        assertEquals(2, result.read<List<Any?>>("$.out[0].a").size)
        assertEquals(3, result.read<List<Any?>>("$.out[0].a[1].b[0].c").size)
    }

    @Test
    fun `keeps sibling fields written by different rules under the same deep object`() {
        val result =
            transform(
                PathMapping(deepValue, "$.out.a.b.c.d.x"),
                PathMapping("$.bank.name", "$.out.a.b.c.d.y"),
            )

        assertEquals(mapOf("x" to "deep", "y" to "SF Bank"), result.find("$.out.a.b.c.d"))
    }

    @Test
    fun `skips the mapping without error when the 5th-level source is missing`() {
        val output =
            transform(PathMapping("$.bank.meta.l1.l2.l3.l4.l5.missing", "$.out.a.b.c.d.e"))
                .json<Map<String, Any?>>()

        assertFalse(output.containsKey("out"))
    }

    @Test
    fun `writes null when the 5th-level source holds an explicit null`() {
        val result =
            transform(PathMapping("$.bank.meta.l1.l2.l3.l4.l5.nullValue", "$.out.a.b.c.d.e"))

        val d = result.find("$.out.a.b.c.d") as Map<*, *>?
        assertTrue(d != null && d.containsKey("e"), "expected key 'e' with null value: $d")
        assertEquals(null, d!!["e"])
    }

    @Test
    fun `omits the field when the null policy is OMIT and the source holds null`() {
        val omitting = JsonPathTransformationProvider(nullValuePolicy = NullValuePolicy.OMIT)

        val output =
            transform(
                    PathMapping("$.bank.meta.l1.l2.l3.l4.l5.nullValue", "$.out.a.b.c.d.e"),
                    transformer = omitting,
                )
                .json<Map<String, Any?>>()

        assertFalse(output.containsKey("out"))
    }

    @Test
    fun `writes a constant without source 5 levels deep`() {
        val result =
            transform(
                PathMapping(
                    target = "$.out.a.b.c.d",
                    additionalTransform = SourceTransform(constantSourceValue = "const"),
                )
            )

        assertEquals("const", result.find("$.out.a.b.c.d"))
    }
}
