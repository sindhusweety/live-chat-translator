// Top-level build file. Plugin versions are declared here and applied in
// app/build.gradle.kts. Chaquopy is the open-source plugin that embeds a
// real CPython interpreter inside the Android app, letting Kotlin call
// directly into the shared translator_core Python package.
// https://chaquo.com/chaquopy/ -- fully open-source and free under MIT
// since v12.0.1, published on Maven Central.

plugins {
    id("com.android.application") version "8.4.1" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    id("com.chaquo.python") version "16.0.0" apply false
}
