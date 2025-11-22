plugins {
    id("app.base")
    alias(libs.plugins.flyway)
    `java-library`
}

val flywayMigration = configurations.create("flywayMigration")

dependencies {
    implementation(project(":sf-core"))

    implementation(libs.spring.r2dbc)

    runtimeOnly(libs.pg.jdbc)
    runtimeOnly(libs.pg.r2dbc)
    runtimeOnly(libs.slf4j)
    flywayMigration(libs.pg.jdbc)
}

tasks.flywayMigrate {
    dependsOn("processResources")
}

flyway {
    configurations = arrayOf("flywayMigration")
}

//tasks.named<nu.studer.gradle.jooq.JooqGenerate>("generateJooq") {
//	// ensure database schema has been prepared by Flyway before generating the jOOQ sources
//	dependsOn("flywayMigrate")
//
//	// declare Flyway migration scripts as inputs on the jOOQ task
//	inputs.files(fileTree("${project.projectDir}/src/main/resources/db/migration"))
//		.withPropertyName("migrations")
//		.withPathSensitivity(PathSensitivity.RELATIVE)
//
//	// make jOOQ task participate in incremental builds and build caching
//	allInputsDeclared.set(true)
//	outputs.cacheIf { true }
//}
