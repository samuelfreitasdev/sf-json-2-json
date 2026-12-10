package br.com.sf.json2json.transformer.internal.path

import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.TransformationException
import com.jayway.jsonpath.Configuration.defaultConfiguration
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class DeeplySetTest {

    @Test
    fun `creates missing parents and keeps siblings when a value is updated`() {

        val json = JsonPath.parse("{}", defaultConfiguration())

        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.c"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.d"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.e.f.g"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.e.f.h"), "asdasdas")

        assertEquals(1, json.read("$.a.b.c", Int::class.java))
        assertEquals(1, json.read("$.a.b.d", Int::class.java))
        assertEquals(1, json.read("$.a.b.e.f.g", Int::class.java))

        // update existing value
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.c"), 11)
        assertEquals(11, json.read("$.a.b.c", Int::class.java))

        // check if existing values are not modified or cleared out
        assertEquals(1, json.read("$.a.b.d", Int::class.java))
        assertEquals(1, json.read("$.a.b.e.f.g", Int::class.java))
        assertEquals("asdasdas", json.read("$.a.b.e.f.h", String::class.java))
    }

    private fun write(document: String, path: String, value: Any? = "V"): String {
        val json = JsonPath.parse(document, defaultConfiguration())
        JsonPathUtils.deeplySet(json, JsonPath.compile(path), value)
        return json.jsonString()
    }

    private fun refused(document: String, path: String): String =
        assertThrows<TransformationException> { write(document, path) }
            .also { assertEquals(ErrorCode.TARGET_NOT_WRITABLE, it.code) }
            .message!!

    @Test
    fun `grows a list with null gaps for values and empty objects for deeper fields`() {
        assertEquals("""{"l":[null,null,"V"]}""", write("{}", "$.l[2]"))
        assertEquals("""{"l":[{},{},{"a":"V"}]}""", write("{}", "$.l[2].a"))
        assertEquals("""{"l":[1,null,null,"V"]}""", write("""{"l":[1]}""", "$.l[3]"))
    }

    @Test
    fun `replaces a null parent with the object or list the next segment needs`() {
        assertEquals("""{"a":{"b":"V"}}""", write("""{"a":null}""", "$.a.b"))
        assertEquals("""{"a":[null,"V"]}""", write("""{"a":null}""", "$.a[1]"))
        assertEquals("""{"l":[{"b":"V"}]}""", write("""{"l":[null]}""", "$.l[0].b"))
        assertEquals("""{"l":[[null,"V"]]}""", write("""{"l":[null]}""", "$.l[0][1]"))
    }

    @Test
    fun `replaces a value in place, keeping the order of its siblings`() {
        assertEquals("""{"x":1,"a":"V","y":3}""", write("""{"x":1,"a":2,"y":3}""", "$.a"))
        assertEquals("""{"l":[1,"V",3]}""", write("""{"l":[1,2,3]}""", "$.l[1]"))
    }

    @Test
    fun `refuses to write through a value or into the wrong kind of container`() {
        assertEquals(
            "Target JsonPath '$['a']['b']' could not be written: its parent is not an object.",
            refused("""{"a":5}""", "$.a.b"),
        )
        refused("""{"a":{}}""", "$.a[0]")
        refused("""{"a":[]}""", "$.a.b")
        refused("""{"l":[5]}""", "$.l[0][0]")
        refused("{}", "$")
    }
}
