plugins {
	id("app.base")
	`java-library`
	id("app.publish")
}

description = "Framework-free model of sf-json2json specifications and the transformer API."

dependencies {
	api(libs.kotlin.coroutines.core)

	runtimeOnly(libs.slf4j)

	testImplementation(libs.kotlin.coroutines.test)
}
