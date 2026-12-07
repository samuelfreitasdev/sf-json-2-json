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

/**
 * The JsonPath and Jackson setup the library uses when none is given. Start from these when you
 * build your own, so the spec model's Kotlin classes can still be read.
 */
object DefaultJsonPathConfiguration {

    /**
     * A JsonPath [Configuration] backed by Jackson with [objectMapperDefault], and
     * `SUPPRESS_EXCEPTIONS`, so a missing path reads as `null` instead of throwing.
     */
    fun configurationDefault(): Configuration =
        Configuration.builder()
            .options(Option.SUPPRESS_EXCEPTIONS)
            .jsonProvider(JacksonJsonProvider(objectMapperDefault()))
            .mappingProvider(JacksonMappingProvider(objectMapperDefault()))
            .build()

    /**
     * An [ObjectMapper] with the Kotlin and Java time modules, ISO-8601 dates, `null` properties
     * left out of the output and unknown properties ignored on input.
     */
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
