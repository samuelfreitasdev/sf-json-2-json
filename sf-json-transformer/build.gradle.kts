plugins {
    id("app.base")
    id("app.publish")
}

description = "Transforms one JSON document into another with declarative JSONPath mappings."

dependencies {
    // The spec model and the API types come from sf-core, so users get it with the library.
    api(project(":sf-core"))
    api(platform(libs.jackson2.bom))
    api(libs.bundles.jackson2)
    api(libs.jsonpath)
    implementation(libs.kotlin.logging)

    testImplementation(libs.kotest.property)
}