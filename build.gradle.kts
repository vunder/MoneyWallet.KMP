// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.1.1" apply false
    kotlin("android") version "1.9.0" apply false
    kotlin("plugin.serialization") version "1.9.0" apply false
    id("com.google.devtools.ksp") version "1.9.0-1.0.13" apply false

    id("com.google.dagger.hilt.android") version "2.47" apply false

    id("com.google.gms.google-services") version "4.3.14" apply false

    id("com.github.ben-manes.versions") version "0.47.0" apply false
    id("com.github.triplet.play") version "3.8.4" apply false
    id("ru.cian.huawei-publish-gradle-plugin") version "1.3.6" apply false
}

// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        google()
        maven(url = "https://jcenter.bintray.com")
        maven(url = "https://kotlin.bintray.com/kotlinx")
        maven(url = "https://developer.huawei.com/repo/")
        gradlePluginPortal()
    }
    dependencies {
        val kotlin_version = "1.9.0"
        val hilt_version = "2.47"
        val junit = "5.10.0"
        val room = "2.5.2"
        val coroutines = "1.7.1"
        val serialization = "1.5.1"

        classpath("de.mannodermaus.gradle.plugins:android-junit5:1.8.2.1")

        //TODO: Fix
        val taskName =
            gradle.startParameter.taskNames.toString().lowercase(java.util.Locale.getDefault())
//        // NOTE: Do not place your application dependencies here; they belong
//        // in the individual module build.gradle files

        // https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-sdk-changenotes-0000001058732550
        // TODO: Apply conditionally
//        if (taskName.contains("huawei")) {
        classpath("com.huawei.agconnect:agcp:1.9.1.300")
//        }
    }
}

val taskName = gradle.startParameter.taskNames.toString().lowercase(java.util.Locale.getDefault())
if (taskName.contains("google") || taskName.contains("rustore"))
    apply<com.google.gms.googleservices.GoogleServicesPlugin>()
if (taskName.contains("huawei")) {
    apply<com.huawei.agconnect.agcp.AGCPlugin>()
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}
