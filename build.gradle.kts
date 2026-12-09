plugins {
    base
    id("idea")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
}

allprojects {
    // A subgroup of the Maven Central namespace br.com.samuelfreitas (verified through the domain
    // samuelfreitas.com.br); packages stay br.com.sf.json2json.
    group = "br.com.samuelfreitas.json2json"
}

repositories {
    mavenLocal()
    mavenCentral()
}

spotless {
    format("misc") {
        target("**/.gitignore")
        targetExclude("**/node_modules/**", "**/.gradle/**", "**/build/**", "**/dist/**")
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
