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

dependencies {
    implementation(libs.bundles.kotlin)
    implementation(libs.bundles.kotlin.coroutines)

    testImplementation(libs.kotlin.coroutines.test)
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
