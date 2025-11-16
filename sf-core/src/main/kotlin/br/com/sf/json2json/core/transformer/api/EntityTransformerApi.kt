package br.com.sf.json2json.core.transformer.api

import br.com.sf.json2json.core.transformer.model.TransformationModel

interface EntityTransformerApi {
    fun transform(
        input: Map<String, Any?>,
        spec: TransformationModel,
    ): Map<String, Any?>
}
