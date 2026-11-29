/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

import java.util.Properties
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.inputStream

pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

val localProperties =
    Properties().apply {
      val localPropertiesPath = rootDir.toPath() / "local.properties"
      if (localPropertiesPath.exists()) {
        load(localPropertiesPath.inputStream())
      }
    }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven {
      url = uri("https://maven.pkg.github.com/meta/meta-wearables-dat-android")
      credentials {
        username = "" // not needed
        password = System.getenv("GITHUB_TOKEN") ?: localProperties.getProperty("github_token")
      }
    }
  }
}

rootProject.name = "CameraAccess"

include(":app")

// South African translation engine: the sa-translate repo, included with git subtree.
include(":satranslate")
project(":satranslate").projectDir = file("sa-translate/satranslate")

// Security floors (GitHub Dependabot alerts, 29 Nov 2026). Libraries pulled in by the build tools themselves (the
// Android Gradle plugin, its test runner and the accessibility test library) are raised to the first fixed
// version in every configuration, including the plugins' own classpath. A version that is already newer is left
// alone. Remove a line once the tool that brings it in ships the fix itself.
val securityFloors = mapOf(
    "io.netty" to "4.1.137.Final",
    "org.bouncycastle" to "1.85",
    "com.fasterxml.jackson.core:jackson-core" to "2.21.7",
    "com.fasterxml.jackson.core:jackson-databind" to "2.21.7",
    "org.jsoup:jsoup" to "1.23.2",
    "org.jdom:jdom2" to "2.0.6.1",
    "org.bitbucket.b_c:jose4j" to "0.9.6",
    "org.apache.commons:commons-compress" to "1.28.0",
    "com.google.protobuf:protobuf-java" to "3.25.5",
    "com.google.protobuf:protobuf-kotlin" to "3.25.5",
    "com.google.guava:guava" to "33.7.2", // -android in the app, -jre for the build tools (see below)
    "io.opentelemetry:opentelemetry-api" to "1.67.0",
)

fun versionParts(v: String) = v.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toLong() }

fun isOlder(v: String, floor: String): Boolean {
  val a = versionParts(v); val b = versionParts(floor)
  for (i in 0 until maxOf(a.size, b.size)) {
    val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
    if (x != y) return x < y
  }
  return false
}

// guavaFlavour: the app gets Guava's Android build; the build tools (plugin classpath) get the desktop -jre build.
fun Configuration.applySecurityFloors(guavaFlavour: String) = resolutionStrategy.eachDependency {
  val floor = securityFloors["${requested.group}:${requested.name}"] ?: securityFloors[requested.group] ?: return@eachDependency
  val v = requested.version ?: return@eachDependency
  if (v.isEmpty() || !v[0].isDigit() || !isOlder(v, floor)) return@eachDependency
  val flavour = if (requested.name == "guava") guavaFlavour else ""
  useVersion(floor + flavour)
  because("security floor (Dependabot alert)")
}

gradle.beforeProject {
  buildscript.configurations.configureEach { applySecurityFloors("-jre") }
  configurations.configureEach { applySecurityFloors("-android") }
}
