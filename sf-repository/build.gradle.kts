buildscript {
    dependencies {
        classpath(libs.flyway.postgresql)
    }
}

plugins {
    id("app.base")
    alias(libs.plugins.spring.dependency)
    alias(libs.plugins.kotlin.spring)

    alias(libs.plugins.flyway)
}

dependencies {
    implementation(project(":sf-domain"))
    implementation(libs.bundles.kotlin.coroutines)
    implementation(libs.kotlin.reflect)

    implementation(libs.bundles.spring)
    implementation(libs.bundles.flyway)
    implementation(libs.bundles.spring.data)
    // The JSON column converters read the spec model's Kotlin data classes.
    implementation(platform(libs.jackson.bom))
    implementation(libs.jackson.kotlin)

    runtimeOnly(libs.pg.jdbc)
    runtimeOnly(libs.pg.r2dbc)
    runtimeOnly(libs.slf4j)
    implementation(kotlin("stdlib"))

    testImplementation(libs.bundles.spring.test)
    testImplementation(platform(libs.testcontainers.bom))
    testImplementation(libs.bundles.testcontainers)
}

tasks.flywayMigrate {
    dependsOn("processResources")
}

flyway {
    url = project.property("flyway.url").toString()
    user = project.property("flyway.user").toString()
    password = project.property("flyway.password").toString()
    driver = project.property("flyway.driver").toString()
    locations = arrayOf("classpath:db/migration/")
    cleanDisabled = false
}