package br.com.sf.json2json.config

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.transformer.api.JsonTransformer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Plugs the JsonPath engine into the [EntityTransformerApi] port. */
@Configuration
class TransformerConfig {

    @Bean fun entityTransformer(): EntityTransformerApi = JsonTransformer()
}
