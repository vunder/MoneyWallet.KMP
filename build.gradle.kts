// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.jetbrainsKotlin) apply false
    alias(libs.plugins.jetbrainsKotlinParcelize) apply false
    alias(libs.plugins.jetbrainsKotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.daggerHilt) apply false
    alias(libs.plugins.googleServices) apply false

    alias(libs.plugins.gradleVersions) apply false
    alias(libs.plugins.googlePublish) apply false
    alias(libs.plugins.huaweiPublish) apply false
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
//        // NOTE: Do not place your application dependencies here; they belong
//        // in the individual module build.gradle files

        val taskName = gradle.startParameter.taskNames.toString()
        if (taskName.contains("google", true) || taskName.contains("rustore", true))
            classpath("com.google.gms:google-services:4.3.14")
        // https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-sdk-changenotes-0000001058732550
        // TODO: Apply conditionally
        if (taskName.contains("huawei", true)) {
            classpath("com.android.tools.build:gradle:8.1.2")
            classpath("com.huawei.agconnect:agcp:1.9.1.301")
        }

        classpath(libs.androidx.navigation.safeargs)
    }
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

tasks.withType<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask> {
    rejectVersionIf {
        isNonStable(candidate.version)
    }
}

subprojects {
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions {
            if (project.findProperty("composeCompilerReports") == "true") {
                freeCompilerArgs.addAll(
                    listOf(
                        "-P",
                        "plugin:androidx.compose.compiler.plugins.kotlin:reportsDestination=${project.projectDir.toPath()}/build/compose_compiler"
                    )
                )
            }
            if (project.findProperty("composeCompilerMetrics") == "true") {
                freeCompilerArgs.addAll(
                    listOf(
                        "-P",
                        "plugin:androidx.compose.compiler.plugins.kotlin:metricsDestination=${project.projectDir.toPath()}/compose_compiler"
                    )
                )
            }
        }
    }
}
