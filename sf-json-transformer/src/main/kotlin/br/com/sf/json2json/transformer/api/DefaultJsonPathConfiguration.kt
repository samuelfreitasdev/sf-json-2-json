package br.com.sf.json2json.transformer.api

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.databind.util.StdDateFormat
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinFeature
import com.fasterxml.jackson.module.kotlin.KotlinModule
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.Option
import com.jayway.jsonpath.spi.json.JacksonJsonProvider
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider

object DefaultJsonPathConfiguration {

    fun configurationDefault(): Configuration =
        Configuration.builder()
            .options(Option.SUPPRESS_EXCEPTIONS)
            .jsonProvider(JacksonJsonProvider(objectMapperDefault()))
            .mappingProvider(JacksonMappingProvider(objectMapperDefault()))
            .build()

    fun objectMapperDefault(): ObjectMapper =
        ObjectMapper()
            .registerModules(
                KotlinModule.Builder()
                    .enable(KotlinFeature.NullIsSameAsDefault)
                    .enable(KotlinFeature.NullToEmptyMap)
                    .enable(KotlinFeature.NullToEmptyCollection)
                    .build()
            )
            .registerModule(JavaTimeModule())
            .setDateFormat(StdDateFormat()) // ISO8601DateFormat is deprecated
            .setDefaultPropertyInclusion(JsonInclude.Include.NON_NULL)
            .enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
}
