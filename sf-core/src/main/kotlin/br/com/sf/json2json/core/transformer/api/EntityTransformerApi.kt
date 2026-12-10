package br.com.sf.json2json.core.transformer.api

import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedTransformation

/**
 * Port of the transformation engine: turns one JSON document into another as a [MappingSpec]
 * describes. `sf-json-transformer` implements it with `JsonTransformer`.
 */
interface EntityTransformerApi {
    /**
     * Transforms [input], a JSON value read as a `Map` (object) or a `List` (array), into a new
     * object as described by [spec].
     */
    fun transform(input: Any, spec: MappingSpec): Map<String, Any?>

    /**
     * Transforms like [transform], and also tells which input paths each mapping read and which
     * output paths it wrote.
     */
    fun trace(input: Any, spec: MappingSpec): TracedTransformation

    /**
     * Checks [spec] without transforming anything; throws the implementation's error if invalid.
     */
    fun validate(spec: MappingSpec)
}
