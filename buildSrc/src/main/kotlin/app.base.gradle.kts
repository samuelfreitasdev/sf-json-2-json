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

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(libs.bundles.kotlin)
    implementation(libs.bundles.kotlin.coroutines)

    testImplementation(libs.kotlin.coroutines.test)
    testImplementation(libs.bundles.junit)
}

tasks {
    kotlin {
        jvmToolchain(21)
    }

    withType<Test> {
        useJUnitPlatform()
    }

    register<Jar>("sourcesJar") {
        archiveClassifier.set("sources")
        archiveExtension.set("jar")
        from(sourceSets["main"].allSource)
    }

    register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        archiveExtension.set("jar")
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
//            .googleStyle()
//            .configure {
//                it.setMaxWidth(100)
//                it.setBlockIndent(4)
//                it.setContinuationIndent(4)
//            }
    }
}
