/**
 * Makes a library module publishable to Maven Central (Central Portal): sources and javadoc jars,
 * signing and the POM metadata Central requires. The javadoc jar holds the KDoc, rendered by Dokka.
 * Apply it to the modules a user depends on (`sf-core`, `sf-json-transformer`); the app modules are
 * not published.
 *
 * `./gradlew publishToMavenLocal` works without credentials. Publishing to Central reads the
 * `mavenCentralUsername`, `mavenCentralPassword`, `signingInMemoryKey` and
 * `signingInMemoryKeyPassword` Gradle properties (the publish workflow passes them as
 * `ORG_GRADLE_PROJECT_*` variables).
 */
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    kotlin("jvm")
    id("org.jetbrains.dokka-javadoc")
    id("com.vanniktech.maven.publish")
}

// The public API is recorded in api/<module>.api; `check` fails when it changes without an update.
kotlin {
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation { enabled.set(true) }
}

tasks.named("check") { dependsOn("checkLegacyAbi") }

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    pom {
        name.set(project.name)
        description.set(provider { project.description })
        url.set("https://github.com/samuelfreitasdev/sf-json-2-json")
        inceptionYear.set("2025")
        licenses {
            license {
                name.set("Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("samuelfreitasdev")
                name.set("Samuel Freitas")
                url.set("https://github.com/samuelfreitasdev")
            }
        }
        scm {
            url.set("https://github.com/samuelfreitasdev/sf-json-2-json")
            connection.set("scm:git:https://github.com/samuelfreitasdev/sf-json-2-json.git")
            developerConnection.set("scm:git:ssh://git@github.com/samuelfreitasdev/sf-json-2-json.git")
        }
    }
}
