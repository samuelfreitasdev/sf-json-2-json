package br.com.sf.json2json.core.util

object ResourcesUtil {
    fun loadResourceAsString(path: String): String {
        val stream =
            ResourcesUtil::class.java.classLoader.getResourceAsStream(path)
                ?: throw IllegalArgumentException("Resource not found: $path")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
