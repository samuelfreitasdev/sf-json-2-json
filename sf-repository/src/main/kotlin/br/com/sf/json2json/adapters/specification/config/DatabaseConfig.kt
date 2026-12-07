package br.com.sf.json2json.adapters.specification.config

import br.com.sf.json2json.adapters.specification.config.converter.JsonToTransformationModelConverter
import br.com.sf.json2json.adapters.specification.config.converter.TransformationModelToJsonConverter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.r2dbc.config.EnableR2dbcAuditing
import org.springframework.data.r2dbc.convert.R2dbcCustomConversions
import org.springframework.data.r2dbc.dialect.PostgresDialect
import tools.jackson.databind.ObjectMapper

/**
 * Connection, Flyway and repositories come from Spring Boot's auto-configuration (`spring.r2dbc.*`
 * and `spring.flyway.*`); this only adds auditing and the JSON column mapping of the spec model.
 */
@Configuration
@EnableR2dbcAuditing
class DatabaseConfig {

    @Bean
    fun r2dbcCustomConversions(objectMapper: ObjectMapper): R2dbcCustomConversions =
        R2dbcCustomConversions.of(
            PostgresDialect.INSTANCE,
            listOf(
                TransformationModelToJsonConverter(objectMapper),
                JsonToTransformationModelConverter(objectMapper),
            ),
        )
}
