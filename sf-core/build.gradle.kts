plugins {
	id("app.base")
	`java-library`
	id("app.publish")
}

description = "Framework-free model of sf-json2json specifications and the transformer API."

dependencies {
	// The model must read and write the spec JSON with the Jackson the library uses.
	testImplementation(platform(libs.jackson2.bom))
	testImplementation(libs.bundles.jackson2)
}
