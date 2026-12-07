package br.com.sf.json2json.core.transformer.api

import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.core.transformer.model.TransformationModel

/**
 * Port of the transformation engine: turns one JSON document into another as a
 * [TransformationModel] describes. `sf-json-transformer` implements it with
 * `JsonEntityTransformer`.
 */
interface EntityTransformerApi {
    /**
     * Transforms [input], a JSON value read as a `Map` (object) or a `List` (array), into a new
     * object as described by [spec].
     */
    fun transform(input: Any, spec: TransformationModel): Map<String, Any?>

    /**
     * Transforms like [transform], and also tells which input paths each mapping read and which
     * output paths it wrote.
     */
    fun trace(input: Any, spec: TransformationModel): TracedTransformation

    /**
     * Checks [spec] without transforming anything; throws the implementation's error if invalid.
     */
    fun validate(spec: TransformationModel)
}
