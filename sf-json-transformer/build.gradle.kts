plugins {
    id("app.base")
}

dependencies {
    implementation(project(":sf-core"))
    api(platform(libs.jackson2.bom))
    api(libs.bundles.jackson2)
    api(libs.jsonpath)
    implementation(libs.kotlin.logging)
}