# Copyright (c) Meta Platforms, Inc. and affiliates.
# All rights reserved.
#
# This source code is licensed under the license found in the
# LICENSE file in the root directory of this source tree.

# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ---- OpenVision ----
# Data classes saved/loaded with Gson (field names must survive).
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.history.** { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.Meeting { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.Segment { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingSummary { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.ActionItem { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NoteStore$Note { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FaceRecognition$KnownFace { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory$Item { *; }
-keep class com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory$Category { *; }
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Native / reflection-heavy libraries.
# LiteRT-LM (offline brain): its JNI code calls back into these classes by name, and it reads tools by reflection.
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
-keep class ai.onnxruntime.** { *; }
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**
-keep class com.meta.wearable.** { *; }
-keep class io.getstream.** { *; }
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**

# Optional annotation/helper classes referenced by the Meta glasses SDK (not shipped).
-dontwarn com.facebook.common.**
-dontwarn com.facebook.infer.annotation.**
-dontwarn com.facebook.secure.**
-keep class com.facebook.** { *; }

# Anthropic Java SDK (Jackson-based models)
-keep class com.anthropic.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn kotlin.reflect.**

# Anthropic SDK -> victools jsonschema-generator (structured outputs): refers to newer java.lang.reflect
# types Android doesn't have. That path isn't used by the app.
-dontwarn java.lang.reflect.AnnotatedParameterizedType
-dontwarn java.lang.reflect.AnnotatedType
-dontwarn com.github.victools.jsonschema.**

# Natural voices (sherpa-onnx): the native code reads these classes' fields and calls the callback by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclassmembers class * implements kotlin.jvm.functions.Function1 { public java.lang.Integer invoke(float[]); }
