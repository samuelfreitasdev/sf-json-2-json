plugins {
    base
    id("idea")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
}

allprojects {
    // The Maven Central namespace of the GitHub account; packages stay br.com.sf.json2json.
    group = "io.github.samuelfreitasdev"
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
