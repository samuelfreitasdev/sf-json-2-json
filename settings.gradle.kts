plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "sf-json2json"

include("sf-webcli")

include("sf-core")
include("sf-domain")
include("sf-app")
include("sf-repository")

include("sf-json-transformer")
include("sf-benchmarks")
