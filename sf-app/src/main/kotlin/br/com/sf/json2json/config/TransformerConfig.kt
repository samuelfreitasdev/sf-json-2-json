package br.com.sf.json2json.config

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.services.CompiledTransformation
import br.com.sf.json2json.services.DirectPathsEngine
import br.com.sf.json2json.services.SpecCompiler
import br.com.sf.json2json.transformer.DefaultJsonPathConfiguration
import br.com.sf.json2json.transformer.JsonTransformer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.JacksonModule

/**
 * Plugs the JsonPath engine into the [EntityTransformerApi] port. The bean is the [JsonTransformer]
 * itself, so the catalog of operators and processors comes from the same engine that runs specs.
 */
@Configuration
class TransformerConfig {

    @Bean fun entityTransformer(): JsonTransformer = JsonTransformer()

    /** Prototype: the engine `?directPaths=true` runs, to compare it with the usual one. */
    @Bean
    fun directPathsEngine() =
        DirectPathsEngine(JsonTransformer.builder().directPathReading(true).build())

    @Bean
    fun specCompiler(transformer: JsonTransformer) = SpecCompiler { spec ->
        val compiled = transformer.compile(spec)
        CompiledTransformation(compiled::transform)
    }

    /** Request bodies and saved specs keep every digit of their numbers, as the engine does. */
    @Bean fun exactNumbers(): JacksonModule = DefaultJsonPathConfiguration.exactNumberModule()
}
