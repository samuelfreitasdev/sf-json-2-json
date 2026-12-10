package br.com.sf.json2json.adapters.specification.config.converter

import br.com.sf.json2json.core.transformer.model.MappingSpec
import io.r2dbc.postgresql.codec.Json
import org.springframework.core.convert.converter.Converter
import org.springframework.data.convert.ReadingConverter
import org.springframework.data.convert.WritingConverter
import tools.jackson.databind.ObjectMapper

/** Stores the spec model in the `JSON` column; [objectMapper] must know Kotlin data classes. */
@WritingConverter
class MappingSpecToJsonConverter(private val objectMapper: ObjectMapper) :
    Converter<MappingSpec, Json> {
    override fun convert(source: MappingSpec): Json =
        Json.of(objectMapper.writeValueAsString(source))
}

@ReadingConverter
class JsonToMappingSpecConverter(private val objectMapper: ObjectMapper) :
    Converter<Json, MappingSpec> {
    override fun convert(source: Json): MappingSpec =
        objectMapper.readValue(source.asString(), MappingSpec::class.java)
}
