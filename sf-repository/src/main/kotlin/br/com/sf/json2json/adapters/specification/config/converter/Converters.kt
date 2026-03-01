package br.com.sf.json2json.adapters.specification.config.converter

import br.com.sf.json2json.core.transformer.model.TransformationModel
import io.github.oshai.kotlinlogging.KotlinLogging
import io.r2dbc.postgresql.codec.Json
import org.springframework.core.convert.converter.Converter
import org.springframework.data.convert.ReadingConverter
import org.springframework.data.convert.WritingConverter
import tools.jackson.databind.ObjectMapper

@WritingConverter
class TransformationModelToJsonConverter() : Converter<TransformationModel, Json?> {
    private val objectMapper: ObjectMapper = ObjectMapper()

    override fun convert(source: TransformationModel): Json {
        return runCatching { Json.of(objectMapper.writeValueAsString(source)) }
            .onFailure { logger.error(it) { "Error converting model to json" } }
            .getOrDefault(Json.of(""))
    }

    companion object {
        private val logger = KotlinLogging.logger {}
    }
}

@ReadingConverter
class JsonToTransformationModelConverter() : Converter<Json, TransformationModel?> {
    private val objectMapper: ObjectMapper = ObjectMapper()

    override fun convert(json: Json): TransformationModel? {
        return runCatching {
                objectMapper.readValue<TransformationModel>(
                    json.asString(),
                    TransformationModel::class.java,
                )
            }
            .onFailure { logger.error(it) { "Error converting json to model" } }
            .getOrNull()
    }

    companion object {
        private val logger = KotlinLogging.logger {}
    }
}
