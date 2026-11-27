/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.jetbrains.kotlin.android)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "com.meta.wearable.dat.externalsampleapps.cameraaccess"
  compileSdk = 35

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

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("debug")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
  }
  kotlinOptions { jvmTarget = "1.8" }
  buildFeatures { compose = true }
  androidResources { noCompress += "tflite" } // MediaPipe memory-maps the model
  composeOptions { kotlinCompilerExtensionVersion = "1.5.1" }
  packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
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
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.exifinterface)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.material.icons.extended)
  implementation(libs.androidx.material3)
  implementation(libs.kotlinx.collections.immutable)
  implementation(libs.mwdat.core)
  implementation(libs.mwdat.camera)
  implementation(libs.mwdat.mockdevice)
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
  // Claude backend (official Anthropic Java SDK)
  implementation(libs.anthropic.java)
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.uiautomator)
  androidTestImplementation(libs.androidx.test.rules)
  androidTestImplementation(libs.atf)
  // Gemma 4 speed test only (GemmaBenchmarkTest); not in the app itself yet
  androidTestImplementation("com.google.ai.edge.litertlm:litertlm-android:0.19.1")
}

// LiteRT-LM is built with a newer Kotlin than this project; only the test code reads it.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  if (name.contains("AndroidTest")) compilerOptions.freeCompilerArgs.add("-Xskip-metadata-version-check")
}

/** Commit count of the current checkout (1 if git isn't available, e.g. a source zip). */
fun gitCommitCount(): Int = try {
  val p = ProcessBuilder("git", "rev-list", "--count", "HEAD").directory(rootDir).redirectErrorStream(true).start()
  p.inputStream.bufferedReader().readText().trim().toInt().also { p.waitFor() }
} catch (e: Exception) { 1 }
