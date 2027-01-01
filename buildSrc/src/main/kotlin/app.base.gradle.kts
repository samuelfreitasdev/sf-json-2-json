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

// Bytecode and JDK API for Java 21, whatever JDK runs the build: the published library must keep
// working on 21 even when it is built (or tested, as CI does) on a newer JDK.
java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        freeCompilerArgs.add("-Xjdk-release=21")
    }
}

tasks {

    withType<Test> {
        useJUnitPlatform()
        // A test that hangs fails with its name instead of holding the build until CI gives up.
        systemProperty("junit.jupiter.execution.timeout.default", "2 m")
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
