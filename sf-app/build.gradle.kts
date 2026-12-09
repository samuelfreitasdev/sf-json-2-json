import com.gorylenko.GitPropertiesPluginExtension

plugins {
    id("app.base")
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.git.properties)
}

dependencies {

    implementation(project(":sf-domain"))
    implementation(project(":sf-repository"))
    implementation(project(":sf-json-transformer"))

    implementation(libs.bundles.kotlin.coroutines)
    implementation(libs.kotlin.reflect)
    implementation(libs.bundles.spring)
    implementation(libs.bundles.spring.data)
    implementation(libs.springdoc.openapi)

    // Versions come from Spring Boot's dependency management, like every other app library.
    implementation(libs.bundles.jackson)

    annotationProcessor(libs.spring.annotations)
    developmentOnly(libs.spring.compose)
    developmentOnly(libs.spring.devtools)

    runtimeOnly(libs.pg.r2dbc)
    runtimeOnly(libs.pg.jdbc)

    testImplementation(libs.kotlin.coroutines.test)
    testImplementation(libs.bundles.spring.test)
    testImplementation(libs.bundles.junit)

    testImplementation(platform(libs.testcontainers.bom))
    testImplementation(libs.bundles.testcontainers)
}

tasks {
    processResources {
        dependsOn(":build", ":sf-webcli:bundle")
        // The web client is served by Spring from classpath:/static
        from(rootProject.file("sf-webcli/dist")) { into("static") }
        doLast {
            val resourceDest = project.layout.buildDirectory.dir("resources/main").get()

            val appProps = project.properties.filterKeys {
                it == "environmentName" || it.startsWith("flyway") || it.startsWith("db")
            }

            project.copy {
                from("src/main/resources")
                include("**/*.yml")
                filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to appProps)
                into(resourceDest.asFile)
                logger.quiet("Replacing properties resources")
            }

        }
    }
}

configure<GitPropertiesPluginExtension> {
    dotGitDirectory.set(file("${project.rootDir}/.git"))
    dateFormat = "yyyy-MM-dd'T'HH:mmZ"
    dateFormatTimeZone = "GMT"
}

tasks {
    test {
        // WebClientExamplesTest runs the web client's examples on the engine
        inputs.files(
            rootProject.files(
                "sf-webcli/src/components/pages/debuggerExamples.json",
                "sf-webcli/src/components/pages/operationExamples.json",
            )
        )
    }
    bootRun {
        // compose.yaml lives at the repository root
        workingDir = rootDir
        jvmArgs("-XX:+UseZGC")
    }
}

