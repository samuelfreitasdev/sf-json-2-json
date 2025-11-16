plugins {
    id("app.base")
}

dependencies {
    implementation(project(":sf-core"))
    implementation(libs.bundles.jackson)
    implementation(libs.jsonpath)
    implementation(libs.kotlin.logging)
}