import net.researchgate.release.ReleaseExtension

plugins {
    base
    id("idea")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
    alias(libs.plugins.release)
}

allprojects {
    group = "com.sf"
    description = "Json to Json transformation library using Kotlin + Spring Boot"
}

repositories {
    mavenLocal()
    mavenCentral()
}

spotless {
    format("misc") {
        target("**/.gitignore")
        targetExclude("**/node_modules/**")
        leadingSpacesToTabs()
        trimTrailingWhitespace()
        endWithNewline()
    }
    format("markdown") {
        target("*.md")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

configure<ReleaseExtension> {
    tagTemplate.set("v$version")
    with(git) {
        requireBranch.set("master")
    }
}
