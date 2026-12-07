package br.com.sf.json2json.core.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel

interface EntityTransformerApi {
    /**
     * Transforms [input], a JSON value read as a `Map` (object) or a `List` (array), into a new
     * object as described by [spec].
     */
    fun transform(input: Any, spec: TransformationModel): Map<String, Any?>

    /**
     * Checks [spec] without transforming anything; throws the implementation's error if invalid.
     */
    fun validate(spec: TransformationModel)
}
