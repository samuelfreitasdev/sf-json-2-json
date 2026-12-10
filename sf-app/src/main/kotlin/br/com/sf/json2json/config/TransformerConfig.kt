package br.com.sf.json2json.config

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.transformer.JsonTransformer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Plugs the JsonPath engine into the [EntityTransformerApi] port. The bean is the [JsonTransformer]
 * itself, so the catalog of operators and processors comes from the same engine that runs specs.
 */
@Configuration
class TransformerConfig {

    @Bean fun entityTransformer(): JsonTransformer = JsonTransformer()
}
