// package br.com.sf.json2json.app.config.rest
//
// import org.flywaydb.core.Flyway
// import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
// import org.springframework.boot.autoconfigure.flyway.FlywayProperties
// import org.springframework.boot.context.properties.EnableConfigurationProperties
// import org.springframework.context.annotation.Bean
// import org.springframework.context.annotation.Configuration
// import org.springframework.data.r2dbc.config.EnableR2dbcAuditing
//
// @Configuration
// @EnableR2dbcAuditing
// @EnableConfigurationProperties(FlywayProperties::class)
// class DatabaseConfig {
//    @Bean(initMethod = "migrate")
//    @ConditionalOnProperty(
//        prefix = "spring.flyway",
//        name = ["enabled"],
//        havingValue = "true",
//        matchIfMissing = false,
//    )
//    fun flyway(flywayProperties: FlywayProperties): Flyway =
//        Flyway.configure()
//            .dataSource(flywayProperties.url, flywayProperties.user, flywayProperties.password)
//            .locations(*flywayProperties.locations.toTypedArray())
//            .baselineOnMigrate(true)
//            .load()
// }
