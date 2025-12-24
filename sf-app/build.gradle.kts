import com.gorylenko.GitPropertiesPluginExtension

plugins {
    id("app.base")
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.git.properties)
//    alias(libs.plugins.jib)
//    alias(libs.plugins.graalvm)
}

dependencies {

    implementation(project(":sf-core"))
    implementation(project(":sf-repository"))

    implementation(libs.kotlin.coroutines.reactive)
    implementation(libs.kotlin.coroutines.reactor)
    implementation(libs.bundles.spring)
    implementation(libs.bundles.spring.data)
    implementation(libs.springdoc.openapi)

    implementation(platform(libs.jackson.bom))
    implementation(libs.bundles.jackson)

    annotationProcessor(libs.spring.annotations)
    developmentOnly(libs.spring.compose)
    developmentOnly(libs.spring.devtools)

    runtimeOnly(libs.slf4j)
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
//		val webCli = ":sf-webcli"
//		dependsOn("$webCli:build")
        dependsOn(":build")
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

//			val webCliOrigin = project(webCli).layout.buildDirectory.get()
//			val webCliDest = "$resourceDest/public"
//			copy {
//				from(webCliOrigin)
//				into(webCliDest)
//			}
//			logger.quiet("Cli Resources: move from $webCliOrigin to $webCliDest")
        }
    }
}

//graalvmNative {
//    toolchainDetection.set(true)
//}

configure<GitPropertiesPluginExtension> {
    dotGitDirectory.set(file("${project.rootDir}/.git"))
    dateFormat = "yyyy-MM-dd'T'HH:mmZ"
    dateFormatTimeZone = "GMT"
}

tasks {
    bootRun {
        jvmArgs(
            "--sun-misc-unsafe-memory-access=allow",
            "--enable-native-access=ALL-UNNAMED",
            "-XX:+UnlockExperimentalVMOptions",
            "-XX:+UnlockDiagnosticVMOptions",
            "-XX:+UseZGC",
            "-XX:MaxGCPauseMillis = 5",
            "-XX:ZCollectionInterval = 0.5",
            "-XX:+ZProactive",
            "-XX:+AlwaysPreTouch",
            "-XX:+UseNUMA",
            "-XX:+UseFastUnorderedTimeStamps",
            "-XX:+UseAES",
            "-XX:+UseAESIntrinsics",
            "-XX:+UseStringDeduplication",
            "-XX:+OptimizeStringConcat",
            "-XX:+UseDynamicNumberOfGCThreads",
            "-XX:+UseNewCode",
            "-XX:MaxInlineSize = 300",
            "-XX:InitialCodeCacheSize = 256m",
            "-XX:ReservedCodeCacheSize = 256m",
            "-XX:ThreadStackSize = 512k",
            "-XX:+UseFMA",
            "-XX:+UseLoopPredicate",
            "-XX:+UseVectorCmov",
        )
    }
}
