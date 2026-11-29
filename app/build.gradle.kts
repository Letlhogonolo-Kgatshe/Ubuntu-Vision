/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

import java.net.URI
import java.security.MessageDigest
import java.util.Properties

// The private upload key for Play (docs/store/README.md). Never in git: the four values come from local.properties
// (upload.storeFile, upload.storePassword, upload.keyAlias, upload.keyPassword) or, on CI, from environment variables
// (UPLOAD_STORE_FILE, UPLOAD_STORE_PASSWORD, UPLOAD_KEY_ALIAS, UPLOAD_KEY_PASSWORD). Without them, release builds
// fall back to the public sample key, which is fine for testing but must never go to Play.
val uploadSigning: Map<String, String>? = run {
  val local = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
  }
  fun value(prop: String, env: String) = local.getProperty(prop)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }
  val m = mapOf(
    "storeFile" to value("upload.storeFile", "UPLOAD_STORE_FILE"),
    "storePassword" to value("upload.storePassword", "UPLOAD_STORE_PASSWORD"),
    "keyAlias" to value("upload.keyAlias", "UPLOAD_KEY_ALIAS"),
    "keyPassword" to value("upload.keyPassword", "UPLOAD_KEY_PASSWORD"),
  )
  if (m.values.all { it != null } && rootProject.file(m["storeFile"]!!).exists()) m.mapValues { it.value!! } else null
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.jetbrains.kotlin.android)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "com.meta.wearable.dat.externalsampleapps.cameraaccess"
  compileSdk = 36

  buildFeatures { buildConfig = true }

  defaultConfig {
    applicationId = "com.openvision.android"
    minSdk = 31
    targetSdk = 34
    // Build number = number of commits, so every build from a new commit is unique and increasing.
    versionCode = gitCommitCount()
    versionName = (project.findProperty("appVersionName") as String? ?: "0.0.0")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    vectorDrawables { useSupportLibrary = true }
    // Only 64-bit ARM (every current Android phone, incl. the S21): drops the x86/32-bit copies of
    // the ONNX Runtime and MediaPipe native libraries.
    ndk { abiFilters += "arm64-v8a" }
  }

  if (uploadSigning != null) {
    signingConfigs.create("upload") {
      storeFile = rootProject.file(uploadSigning.getValue("storeFile"))
      storePassword = uploadSigning.getValue("storePassword")
      keyAlias = uploadSigning.getValue("keyAlias")
      keyPassword = uploadSigning.getValue("keyPassword")
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // The private upload key when it's set up; otherwise the public sample key (testing only, never Play).
      signingConfig = if (uploadSigning != null) signingConfigs.getByName("upload") else signingConfigs.getByName("debug")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
  }
  buildFeatures { compose = true }
  // Lint reports everything; CI's Security checks fail only on Security-category errors (.github/workflows/security.yml).
  lint { abortOnError = false }
  androidResources { noCompress += "tflite" } // MediaPipe memory-maps the model
  composeOptions { kotlinCompilerExtensionVersion = "1.5.1" }
  packaging {
    resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    // Only arm64 ships (abiFilters); sherpa-onnx's other-ABI copies of ONNX Runtime would clash before filtering.
    jniLibs { excludes += listOf("lib/x86/**", "lib/x86_64/**", "lib/armeabi-v7a/**") }
  }
  signingConfigs {
    getByName("debug") {
      storeFile = file("sample.keystore")
      storePassword = "sample"
      keyAlias = "sample"
      keyPassword = "sample"
    }
  }
}

dependencies {
  implementation(libs.androidx.activity.compose)
  // Applies the startup profile (src/main/baseline-prof.txt) on install, so the app opens faster.
  implementation(libs.androidx.profileinstaller)
  implementation(libs.androidx.biometric)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.exifinterface)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.material.icons.extended)
  implementation(libs.androidx.material3)
  implementation(libs.kotlinx.collections.immutable)
  implementation(libs.mwdat.core)
  implementation(libs.mwdat.camera)
  // Fake glasses for testing without hardware: debug builds only (feature audit, 28 Nov).
  debugImplementation(libs.mwdat.mockdevice)
  // VisionClaw additions
  implementation(libs.okhttp)
  implementation(libs.camerax.core)
  implementation(libs.camerax.camera2)
  implementation(libs.camerax.lifecycle)
  implementation(libs.camerax.view)
  implementation(libs.datastore.preferences)
  implementation(libs.gson)
  implementation(libs.mlkit.barcode)
  implementation(libs.mlkit.text)
  implementation(libs.lifecycle.process)
  // Face recognition (on-device): ML Kit finds faces, MediaPipe embeds them
  implementation(libs.mlkit.face.detection)
  implementation(libs.mediapipe.tasks.vision)
  // Offline translation (NLLB-200 / OPUS-MT, ONNX)
  implementation(project(":satranslate"))
  testImplementation(libs.junit)
  implementation(libs.onnxruntime.android)
  // Natural voices (Kokoro) through sherpa-onnx; this build links its own ONNX Runtime, so it doesn't clash with the one above.
  // The AAR isn't on Maven: downloadSherpaOnnx fetches it into app/libs (checked by SHA-256).
  implementation(files("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"))
  implementation(libs.commons.compress)
  // Claude backend (official Anthropic Java SDK)
  implementation(libs.anthropic.java)
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.uiautomator)
  androidTestImplementation(libs.androidx.test.rules)
  androidTestImplementation(libs.atf)
  // Offline brain: Gemma 4 on the phone (offline/OfflineBrain.kt). 0.20 needs AGP 8.9+ (upgraded 29 Nov).
  implementation("com.google.ai.edge.litertlm:litertlm-android:0.20.0")

  // Security floors for libraries that ship inside the app only as dependencies of other libraries (GitHub
  // Dependabot alerts, 29 Nov 2026). Raise or remove a line once the library that brings it in catches up.
  constraints {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.21.7") { because("Dependabot: fixes in 2.21.4 to 2.21.7; via the Anthropic SDK") }
    implementation("com.fasterxml.jackson.core:jackson-core:2.21.7") { because("Dependabot: fixes up to 2.21.7; via the Anthropic SDK") }
    implementation("com.google.guava:guava:33.7.2-android") { because("Dependabot: fix in 33.7.2") }
    implementation("com.google.protobuf:protobuf-javalite:4.27.5") { because("Dependabot: fix in 4.27.5") }
    implementation("io.opentelemetry:opentelemetry-api:1.67.0") { because("Dependabot: fix in 1.67.0") }
  }
}

// LiteRT-LM is built with a newer Kotlin than this project (2.1): read its metadata anyway. Upgrading Kotlin removes this.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  // Java 8 bytecode, set with the compilerOptions DSL (kotlinOptions.jvmTarget is an error from Kotlin 2.2).
  compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
  compilerOptions.freeCompilerArgs.add("-Xskip-metadata-version-check")
}

val SHERPA_AAR = "sherpa-onnx-static-link-onnxruntime-2.0.3.aar"

val downloadSherpaOnnx by tasks.registering {
  val target = file("libs/$SHERPA_AAR")
  val tmp = file("libs/$SHERPA_AAR.part")   // resolved here: the configuration cache doesn't allow project.file() at run time
  // Plain strings captured here: the run-time code below must not reach back into the build script.
  val urlText = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/$SHERPA_AAR"
  outputs.file(target)
  doLast {
    if (target.exists()) return@doLast
    target.parentFile.mkdirs()
    val url = URI(urlText).toURL()
    url.openStream().use { input: java.io.InputStream -> tmp.outputStream().use { out -> input.copyTo(out) } }
    val sha = MessageDigest.getInstance("SHA-256").digest(tmp.readBytes()).joinToString("") { "%02x".format(it) }
    check(sha == "7744a3a8f08f017d59c2d8ed8d9b700345561f5abe9f4e06dc6eaef3a0b977b4") { "sherpa-onnx AAR checksum mismatch: $sha" }
    tmp.renameTo(target)
  }
}
tasks.named("preBuild") { dependsOn(downloadSherpaOnnx) }

/** Commit count of the current checkout (1 if git isn't available, e.g. a source zip). */
// Through providers.exec, so the configuration cache can store it and notices when the commit count changes.
fun gitCommitCount(): Int = try {
  providers.exec {
    commandLine("git", "rev-list", "--count", "HEAD")
    workingDir = rootDir
    isIgnoreExitValue = true
  }.standardOutput.asText.get().trim().toIntOrNull() ?: 1
} catch (e: Exception) { 1 }
