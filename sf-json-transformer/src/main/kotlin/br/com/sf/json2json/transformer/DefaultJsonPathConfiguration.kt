package br.com.sf.json2json.transformer

import br.com.sf.json2json.transformer.internal.json.ExactNumberDeserializer
import com.fasterxml.jackson.annotation.JsonInclude
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.Option
import com.jayway.jsonpath.spi.json.Jackson3JsonProvider
import com.jayway.jsonpath.spi.mapper.Jackson3MappingProvider
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.JacksonModule
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.cfg.EnumFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.module.SimpleModule
import tools.jackson.databind.util.StdDateFormat
import tools.jackson.module.kotlin.KotlinFeature
import tools.jackson.module.kotlin.KotlinModule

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
            .jsonProvider(Jackson3JsonProvider(objectMapperDefault()))
            .mappingProvider(Jackson3MappingProvider(objectMapperDefault()))
            .build()

    /**
     * A Jackson 3 [ObjectMapper] with the Kotlin module, ISO-8601 dates (Java time types are built
     * into Jackson 3), `null` properties left out of the output and unknown properties ignored on
     * input. A decimal read as an untyped value is a `Double` when that holds every digit of it,
     * and a `BigDecimal` otherwise.
     */
    fun objectMapperDefault(): ObjectMapper =
        JsonMapper.builder()
            .addModule(
                KotlinModule.Builder()
                    .enable(KotlinFeature.NullIsSameAsDefault)
                    .enable(KotlinFeature.NullToEmptyMap)
                    .enable(KotlinFeature.NullToEmptyCollection)
                    .build(),
            )
            .addModule(exactNumberModule())
            .defaultDateFormat(StdDateFormat())
            .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
            .enable(EnumFeature.WRITE_ENUMS_USING_TO_STRING)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build()

    /**
     * Makes a mapper read an untyped decimal as a `Double` when that holds every digit of it, and
     * as a `BigDecimal` otherwise: for the mapper that reads an input before the library gets it,
     * as [objectMapperDefault] does. A mapper that buffers the tokens before reading them, as
     * Spring's HTTP decoder does, also needs `DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS`,
     * or the digits are lost before this module sees them.
     */
    fun exactNumberModule(): JacksonModule =
        SimpleModule().addDeserializer(Number::class.java, ExactNumberDeserializer())
}
