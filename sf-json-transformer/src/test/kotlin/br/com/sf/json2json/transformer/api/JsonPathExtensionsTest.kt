package br.com.sf.json2json.transformer.api

import br.com.sf.json2json.transformer.api.utils.JsonPathUtils
import com.jayway.jsonpath.Configuration.defaultConfiguration
import com.jayway.jsonpath.JsonPath
import org.hamcrest.CoreMatchers
import org.hamcrest.MatcherAssert
import org.junit.jupiter.api.Test

class JsonPathExtensionsTest {

    @Test
    fun deeplySet() {

        val json = JsonPath.parse("{}", JsonEntityTransformer.Companion.defaultConfiguration())

        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.c"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.d"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.e.f.g"), 1)
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.e.f.h"), "asdasdas")

        MatcherAssert.assertThat(json.read("$.a.b.c", Int::class.java), CoreMatchers.`is`(1))
        MatcherAssert.assertThat(json.read("$.a.b.d", Int::class.java), CoreMatchers.`is`(1))
        MatcherAssert.assertThat(json.read("$.a.b.e.f.g", Int::class.java), CoreMatchers.`is`(1))

        // update existing value
        JsonPathUtils.deeplySet(json, JsonPath.compile("$.a.b.c"), 11)
        MatcherAssert.assertThat(json.read("$.a.b.c", Int::class.java), CoreMatchers.`is`(11))

        // check if existing values are not modified or cleared out
        MatcherAssert.assertThat(json.read("$.a.b.d", Int::class.java), CoreMatchers.`is`(1))
        MatcherAssert.assertThat(json.read("$.a.b.e.f.g", Int::class.java), CoreMatchers.`is`(1))
        MatcherAssert.assertThat(
            json.read("$.a.b.e.f.h", String()::class.java),
            CoreMatchers.`is`("asdasdas")
        )
    }
}
