plugins {
	alias(libs.plugins.settings.library)
	alias(libs.plugins.settings.compose)
	alias(libs.plugins.kotlin.serialization)
	alias(libs.plugins.ksp)
}

android {
	namespace = "io.github.elnix90.core"
}

ksp {
	arg("room.incremental", "true")
}

dependencies {
	implementation(libs.androidx.core)
	implementation(libs.androidx.ui.graphics)
	implementation(libs.androidx.compose.ui.unit)
	implementation(libs.timber)
	implementation(libs.androidx.compose.runtime)
	implementation(libs.kotlinx.serialization.json)

	api(libs.androidx.room.runtime)
	ksp(libs.androidx.room.compiler)
	api(libs.kotlinx.coroutines.core)

	implementation(libs.dragon.logging)
	implementation(project(":annotations"))

	testImplementation(kotlin("test-junit"))
	testImplementation(libs.json)
}
