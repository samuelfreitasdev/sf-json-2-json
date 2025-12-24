buildscript {
    dependencies {
        classpath(libs.flyway.postgresql)
    }
}

plugins {
    id("app.base")
//    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency)
    alias(libs.plugins.kotlin.spring)

    alias(libs.plugins.flyway)
}

dependencies {
    implementation(project(":sf-core"))

    implementation(libs.bundles.spring)
    implementation(libs.bundles.flyway)
    implementation(libs.bundles.spring.data)
//    implementation(libs.spring.r2dbc)

//    runtimeOnly(libs.pg.jdbc)
//    runtimeOnly(libs.pg.r2dbc)
    runtimeOnly(libs.slf4j)
    implementation(kotlin("stdlib"))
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
repositories {
    mavenCentral()
}