package br.com.sf.json2json.transformer.api

import com.jayway.jsonpath.Configuration

interface TransformationProvider<T : TransformationSpec> {

    /**
     * Create the TransformationSpec from the given Json String
     *
     * @param input, the source string describing the Transformation
     * @return The Transformation Specification
     */
    fun spec(input: String, configuration: Configuration): T

    /**
     * @param source the source
     * @param spec the transformation spec
     * @param configuration
     * @return return the transformed JSON object. The Object structure is whatever is returned by
     *   the underlying JsonProvider.
     */
    fun transform(source: String, spec: T, configuration: Configuration): Map<String, Any?>
}
