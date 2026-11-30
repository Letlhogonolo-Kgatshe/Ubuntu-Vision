/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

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
  // Face detection (ML Kit) only to pixelate bystanders in shared photos (assist/Privacy.kt); no recognition.
  implementation(libs.mlkit.face.detection)
  // Offline translation (NLLB-200 / OPUS-MT, ONNX)
  implementation(project(":satranslate"))
  testImplementation(libs.junit)
  implementation(libs.onnxruntime.android)
  // Natural voices (Kokoro) through sherpa-onnx, on the ONNX Runtime above (one copy for voices and translation).
  // The AAR isn't on Maven: downloadSherpaOnnx builds it into app/libs from the checked download.
  implementation(files("libs/sherpa-onnx-2.0.3-app-ort.aar"))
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

val SHERPA_AAR = "sherpa-onnx-2.0.3-app-ort.aar"

/**
 * Natural voices (sherpa-onnx 2.0.3) on the app's own ONNX Runtime instead of a second copy (saves ~19.5 MB).
 *
 * Downloads sherpa-onnx's shared build (checked by SHA-256) and keeps only its Java classes and the arm64 JNI library,
 * which needs just one symbol from ONNX Runtime: `OrtGetApiBase`, tagged with the ONNX Runtime version it was built
 * against (VERS_1.28.2). The tag is rewritten to the version the app ships (`onnxruntime` in libs.versions.toml), so
 * Android links it to that library. Safe because ONNX Runtime's C API only grows: a library built for 1.28 asks for
 * API version 28, which every later release still serves. The bytes changed are the version string and its hash.
 */
val downloadSherpaOnnx by tasks.registering {
  val target = file("libs/$SHERPA_AAR")
  val tmp = file("libs/sherpa-onnx-2.0.3.aar.part")   // resolved here: the configuration cache doesn't allow project.file() at run time
  // Plain strings captured here: the run-time code below must not reach back into the build script.
  val urlText = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-2.0.3.aar"
  val ortVersion = libs.versions.onnxruntime.get()
  inputs.property("ortVersion", ortVersion)
  outputs.file(target)
  doLast {
    fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    fun elfHash(s: String): Long {
      var h = 0L
      for (c in s.toByteArray()) {
        h = ((h shl 4) + (c.toLong() and 0xff)) and 0xffffffffL
        val g = h and 0xf0000000L
        if (g != 0L) h = h xor (g ushr 24)
        h = h and g.inv() and 0xffffffffL
      }
      return h
    }
    /** Renames the version [from] to [to] (same length) where the library asks for it; returns how many it changed. */
    fun retagVersionNeed(elf: ByteArray, from: String, to: String): Int {
      check(from.length == to.length) { "ONNX Runtime version tag must stay ${from.length} characters: $to" }
      val b = ByteBuffer.wrap(elf).order(ByteOrder.LITTLE_ENDIAN)
      check(b.getInt(0) == 0x464c457f && elf[4].toInt() == 2) { "not a 64-bit ELF library" }
      val shoff = b.getLong(0x28).toInt(); val shentsize = b.getShort(0x3A).toInt(); val shnum = b.getShort(0x3C).toInt()
      fun sec(i: Int) = shoff + i * shentsize
      val verneed = (0 until shnum).first { b.getInt(sec(it) + 4) == 0x6ffffffe }   // SHT_GNU_verneed
      val strtab = b.getLong(sec(b.getInt(sec(verneed) + 40)) + 24).toInt()      // its sh_link: .dynstr
      var off = b.getLong(sec(verneed) + 24).toInt()
      var changed = 0
      while (true) {
        val cnt = b.getShort(off + 2).toInt(); val aux = b.getInt(off + 8); val next = b.getInt(off + 12)
        var a = off + aux
        repeat(cnt) {
          val name = strtab + b.getInt(a + 8)
          val str = String(elf, name, from.length, Charsets.US_ASCII)
          if (str == from && elf[name + from.length].toInt() == 0) {
            check((b.getInt(a).toLong() and 0xffffffffL) == elfHash(from)) { "unexpected version hash" }
            to.toByteArray(Charsets.US_ASCII).copyInto(elf, name)
            b.putInt(a, elfHash(to).toInt())
            changed++
          }
          a += b.getInt(a + 12)
        }
        if (next == 0) break
        off += next
      }
      return changed
    }

    if (target.exists()) return@doLast
    target.parentFile.mkdirs()
    URI(urlText).toURL().openStream().use { input: java.io.InputStream -> tmp.outputStream().use { out -> input.copyTo(out) } }
    val sha = sha256(tmp.readBytes())
    check(sha == "4c766e2e74c9d33d595338c21fe3b305c73ba45d47e96a235675c33142a2ec50") { "sherpa-onnx AAR checksum mismatch: $sha" }
    val jni = "jni/arm64-v8a/libsherpa-onnx-jni.so"
    ZipFile(tmp).use { src: ZipFile ->
      ZipOutputStream(target.outputStream()).use { out: ZipOutputStream ->
        for (e in src.entries()) {
          if (e.isDirectory || (e.name.startsWith("jni/") && e.name != jni)) continue
          var bytes = src.getInputStream(e).use { input -> input.readBytes() }
          if (e.name == jni) {
            check(sha256(bytes) == "14d1162efb19436f5ce2309378f6c92c01ba089828500107ccdd261e07500b1c") { "sherpa-onnx JNI library changed" }
            check(retagVersionNeed(bytes, "VERS_1.28.2", "VERS_$ortVersion") == 1) { "sherpa-onnx JNI library: ONNX Runtime version tag not found" }
          }
          out.putNextEntry(ZipEntry(e.name))
          out.write(bytes)
          out.closeEntry()
        }
      }
    }
    tmp.delete()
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
