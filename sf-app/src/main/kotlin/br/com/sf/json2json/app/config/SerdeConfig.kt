package br.com.sf.json2json.config

import br.com.sf.json2json.core.serialization.Serde
import com.fasterxml.jackson.databind.ObjectMapper
import java.lang.reflect.Type
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class SerdeConfig {
    @Bean
    fun serde(objectMapper: ObjectMapper) =
        object : Serde {
            override fun <T : Any> fromJson(
                content: String,
                type: Type,
            ): T {
                return objectMapper.readValue(content, objectMapper.constructType(type))
            }

            override fun toJson(value: Any): String {
                return objectMapper.writeValueAsString(value)
            }
        }
}
