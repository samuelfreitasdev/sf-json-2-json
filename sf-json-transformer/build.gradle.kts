plugins {
    id("app.base")
    id("app.publish")
}

description = "Transforms one JSON document into another with declarative JSONPath mappings."

dependencies {
    // The spec model and the API types come from sf-core, so users get it with the library.
    api(project(":sf-core"))
    api(platform(libs.jackson.bom))
    api(libs.jackson.databind)
    api(libs.jackson.kotlin)
    api(libs.jsonpath)

    testImplementation(libs.kotest.property)
}