plugins {
    id("app.base")
    `java-library`
}

// The app's domain: versioned specifications and the port that stores them. Not published: the
// library is sf-core + sf-json-transformer.
dependencies {
    api(project(":sf-core"))
    api(libs.kotlin.coroutines.core)
}
