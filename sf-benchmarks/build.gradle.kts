plugins { id("app.base") }

description = "JMH benchmarks of the transformation engine, run on demand and never published."

dependencies {
    implementation(project(":sf-json-transformer"))
    implementation(libs.jmh.core)
    annotationProcessor(libs.jmh.processor)
}

// `build` compiles the benchmarks, so they keep up with the library, but only this task runs them.
tasks.register<JavaExec>("jmh") {
    group = "verification"
    description = "Runs the benchmarks; -PjmhArgs passes JMH options, such as a name pattern."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "org.openjdk.jmh.Main"
    args(providers.gradleProperty("jmhArgs").getOrElse("").split(" ").filter { it.isNotBlank() })
}
