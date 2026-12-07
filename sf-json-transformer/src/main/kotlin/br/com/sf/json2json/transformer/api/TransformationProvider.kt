package br.com.sf.json2json.transformer.api

import com.jayway.jsonpath.Configuration

/**
 * Turns JSON text into a spec of type [T] and applies it. [JsonPathTransformationProvider] is the
 * library's implementation.
 */
interface TransformationProvider<T : TransformationSpec> {

    /**
     * Parses and validates [input], a spec as JSON.
     *
     * @param configuration the JsonPath configuration used to read [input].
     */
    fun spec(input: String, configuration: Configuration): T

    /**
     * Applies [spec] to [source], a JSON document as text, and returns the output object.
     *
     * @param configuration the JsonPath configuration used to read [source].
     */
    fun transform(source: String, spec: T, configuration: Configuration): Map<String, Any?>
}
