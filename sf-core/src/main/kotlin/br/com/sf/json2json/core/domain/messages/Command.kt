package br.com.sf.json2json.core.domain.messages

import br.com.sf.json2json.core.transformer.model.TransformationModel


data class CreateSpecCommand(val name: String, val spec: TransformationModel)

data class DeleteSpecCommand(val name: String)

data class UpdateSpecCommand(val name: String, val spec: TransformationModel)

data class TransformCommand(val source: Map<Any, Any?>, val specificationName: String)