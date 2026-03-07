package br.com.sf.json2json.adapters.specification.config

import br.com.sf.json2json.adapters.specification.config.converter.JsonToTransformationModelConverter
import br.com.sf.json2json.adapters.specification.config.converter.TransformationModelToJsonConverter
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration
import io.r2dbc.postgresql.PostgresqlConnectionFactory
import io.r2dbc.spi.ConnectionFactory
import jdk.jfr.Enabled
import org.flywaydb.core.Flyway
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.flyway.autoconfigure.FlywayProperties
import org.springframework.boot.r2dbc.autoconfigure.R2dbcProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.r2dbc.config.AbstractR2dbcConfiguration
import org.springframework.data.r2dbc.config.EnableR2dbcAuditing
import org.springframework.data.r2dbc.convert.R2dbcCustomConversions
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories
import org.springframework.r2dbc.connection.R2dbcTransactionManager
import org.springframework.transaction.ReactiveTransactionManager
import org.springframework.transaction.reactive.TransactionalOperator

@Configuration
@EnableR2dbcAuditing
@EnableR2dbcRepositories
@EnableConfigurationProperties(FlywayProperties::class, R2dbcProperties::class)
class DatabaseConfig(private val r2dbcProperties: R2dbcProperties) : AbstractR2dbcConfiguration() {

    @Bean(initMethod = "migrate")
    @ConditionalOnProperty(
        prefix = "spring.flyway",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = false,
    )
    fun flyway(flywayProperties: FlywayProperties): Flyway =
        Flyway.configure()
            .dataSource(flywayProperties.url, flywayProperties.user, flywayProperties.password)
            .locations(*flywayProperties.locations.toTypedArray())
            .baselineOnMigrate(true)
            .load()

    override fun connectionFactory(): ConnectionFactory =
        PostgresqlConnectionFactory(
            PostgresqlConnectionConfiguration.builder()
                .host(r2dbcProperties.url!!)
                .database(r2dbcProperties.name!!)
                .username(r2dbcProperties.username!!)
                .password(r2dbcProperties.password!!)
                .build()
        )

    @Bean
    fun reactiveTransactionManager(): ReactiveTransactionManager {
        return R2dbcTransactionManager(connectionFactory())
    }

    @Bean
    fun transactionalOperator(): TransactionalOperator {
        return TransactionalOperator.create(reactiveTransactionManager())
    }

    @Bean
    override fun r2dbcCustomConversions(): R2dbcCustomConversions {
        val converters =
            listOf(TransformationModelToJsonConverter(), JsonToTransformationModelConverter())
        return R2dbcCustomConversions(storeConversions, converters)
    }
}
