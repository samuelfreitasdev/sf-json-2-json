import com.github.gradle.node.npm.task.NpmTask

plugins {
    base
    alias(libs.plugins.node)
}

node {
    // Downloads the official Node.js from nodejs.org, so the build needs no local install.
    download.set(true)
    version.set("26.14.0")
    npmInstallCommand.set("ci")
}

/** Builds the production bundle into `dist/`; `sf-app` serves it as static resources. */
val bundle by
    tasks.registering(NpmTask::class) {
        group = "build"
        description = "Builds the web client bundle"
        dependsOn(tasks.npmInstall)
        args.set(listOf("run", "build"))
        inputs.dir("src")
        inputs.files("index.html", "package.json", "package-lock.json", "vite.config.ts")
        outputs.dir("dist")
    }

tasks.assemble { dependsOn(bundle) }

tasks.clean { delete("dist") }
