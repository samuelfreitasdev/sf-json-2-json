package br.com.sf.json2json.adapters.specification.config.converter

import br.com.sf.json2json.core.transformer.model.TransformationModel
import io.r2dbc.postgresql.codec.Json
import org.springframework.core.convert.converter.Converter
import org.springframework.data.convert.ReadingConverter
import org.springframework.data.convert.WritingConverter
import tools.jackson.databind.ObjectMapper

/** Stores the spec model in the `JSON` column; [objectMapper] must know Kotlin data classes. */
@WritingConverter
class TransformationModelToJsonConverter(private val objectMapper: ObjectMapper) :
    Converter<TransformationModel, Json> {
    override fun convert(source: TransformationModel): Json =
        Json.of(objectMapper.writeValueAsString(source))
}

@ReadingConverter
class JsonToTransformationModelConverter(private val objectMapper: ObjectMapper) :
    Converter<Json, TransformationModel> {
    override fun convert(source: Json): TransformationModel =
        objectMapper.readValue(source.asString(), TransformationModel::class.java)
}
