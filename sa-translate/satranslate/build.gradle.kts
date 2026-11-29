// South African offline translation engine (NLLB-200 + OPUS-MT on ONNX Runtime).
// Built as part of a host app that provides the version catalog (see README).
plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.jetbrains.kotlin.android)
}

android {
  namespace = "za.openvision.satranslate"
  compileSdk = 35
  defaultConfig {
    minSdk = 26
    consumerProguardFiles("consumer-rules.pro")
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
  }
}

// Java 8 bytecode via the compilerOptions DSL (kotlinOptions.jvmTarget is an error from Kotlin 2.2).
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
}

dependencies {
  api(libs.onnxruntime.android)
  implementation(libs.okhttp)
  implementation(libs.gson)
  implementation(libs.kotlinx.coroutines.android)
}
