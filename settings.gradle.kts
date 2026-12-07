plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}
rootProject.name = "sf-json2json"

include("sf-webcli")

include("sf-core")
include("sf-domain")
include("sf-app")
include("sf-repository")

include("sf-json-transformer")
