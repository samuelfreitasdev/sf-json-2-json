package br.com.sf.json2json.transformer.internal.path

import com.jayway.jsonpath.Configuration.defaultConfiguration
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JsonPathExtensionsTest {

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
}
