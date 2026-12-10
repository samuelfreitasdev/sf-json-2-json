package br.com.sf.json2json.transformer.internal.path

import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PathSegmentTest {

    private fun split(path: String) = PathSegment.parse(JsonPath.compile(path).path)

    @Test
    fun `splits keys, indexes and wildcards as JsonPath prints a compiled path`() {
        val segments = split("$.a['b c'][\"it's\"][0][*]['x]y'][-1]")!!

        assertEquals(listOf("a", "b c", "it's", null, null, "x]y", null), segments.map { it.key })
        assertEquals(listOf(null, null, null, 0, null, null, -1), segments.map { it.index })
        assertEquals(PathSegment.WILDCARD, segments[4])
    }

    @Test
    fun `escapes the keys that JsonPath prints as they are, so it reads them back`() {
        listOf("$['it\\'s'][1]", "$['back\\\\slash'].b", "$[\"a b\"][*]").forEach { path ->
            val segments = split(path)!!

            assertEquals(
                segments.map { it.toString() },
                split(PathSegment.text(segments))!!.map { it.toString() },
            )
        }
        assertEquals(
            "$['it\\'s']['back\\\\slash']",
            PathSegment.text(split("$[\"it's\"]['back\\\\slash']")!!),
        )
    }

    @Test
    fun `does not split filters, slices, deep scans or indexes it cannot read`() {
        listOf("$.a[?(@.b)]", "$.a[1:2]", "$..a", "$.a[0,1]").forEach { assertNull(split(it), it) }
        assertNull(PathSegment.parse("$[12345678901]"))
        assertNull(PathSegment.parse("$['open"))
    }
}
