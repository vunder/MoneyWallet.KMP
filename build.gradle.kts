// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.1.1" apply false
    kotlin("android") version "1.9.0" apply false
//    id("com.google.gms.google-services") version "4.3.14" apply false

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

//        classpath("com.android.tools.build:gradle:8.1.1")

        classpath("de.mannodermaus.gradle.plugins:android-junit5:1.8.2.1")
//        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin_version")
        classpath("org.jetbrains.kotlin:kotlin-serialization:$kotlin_version")
        classpath("com.google.dagger:hilt-android-gradle-plugin:$hilt_version")

        // Gradle dependency check plugin
//        classpath("com.github.ben-manes:gradle-versions-plugin:0.47.0")

        // Google Play publish plugin
//        classpath("com.github.triplet.gradle:play-publisher:3.8.4")
        // Huawei AppGallery publish plugin
//        classpath("ru.cian:huawei-publish-gradle-plugin:1.3.6")

        //TODO: Fix
//        var taskName = getGradle().getStartParameter().getTaskNames().toString().toLowerCase()
//        // NOTE: Do not place your application dependencies here; they belong
//        // in the individual module build.gradle files
//        if (taskName.contains("google") || taskName.contains("rustore"))
//            classpath("com.google.gms:google-services:4.3.14")
//
//        // https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-sdk-changenotes-0000001058732550
//        if (taskName.contains("huawei"))
//            classpath("com.huawei.agconnect:agcp:1.9.1.300")
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}
