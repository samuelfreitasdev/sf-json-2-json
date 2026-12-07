plugins {
    java
    kotlin("jvm")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
}

repositories {
    mavenLocal()
    mavenCentral()
}

// Only what every module needs: the Kotlin plugin adds the stdlib. Coroutines, logging and
// reflection are declared by the modules that use them, so the published library does not pull
// them (or Reactor) into its users' builds.
dependencies {
    testImplementation(libs.bundles.junit)
}

tasks {

    withType<Test> {
        useJUnitPlatform()
    }
}

spotless {
    kotlin {
        targetExclude(
            fileTree(project.projectDir) {
                include("build/generated-src/**")
            }
        )
        ktfmt()
            .kotlinlangStyle()
    }
}
