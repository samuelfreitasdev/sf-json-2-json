buildscript {
    dependencies {
        classpath(libs.flyway.postgresql)
    }
}

plugins {
    id("app.base")
    alias(libs.plugins.flyway)
    `java-library`
}

dependencies {
    implementation(project(":sf-core"))

    implementation(libs.bundles.spring)
    implementation(libs.bundles.flyway)
    implementation(libs.spring.r2dbc)

    runtimeOnly(libs.pg.jdbc)
    runtimeOnly(libs.pg.r2dbc)
    runtimeOnly(libs.slf4j)
}

tasks.flywayMigrate {
    dependsOn("processResources")
}

flyway {
    url = project.property("flyway.url").toString()
    user = project.property("flyway.user").toString()
    password = project.property("flyway.password").toString()
    driver = project.property("flyway.driver").toString()
    locations = arrayOf("classpath:db/specific/postgres")
    cleanDisabled = false
}