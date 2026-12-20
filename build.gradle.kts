import com.github.benmanes.gradle.versions.reporter.PlainTextReporter
import com.github.benmanes.gradle.versions.updates.resolutionstrategy.ComponentSelectionWithCurrent

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false

    alias(libs.plugins.jetbrainsKotlin) apply false
    alias(libs.plugins.jetbrainsKotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.buildKonfig) apply false
    alias(libs.plugins.stability.analyzer) apply false

    alias(libs.plugins.gradleVersions) apply false
    alias(libs.plugins.googlePublish) apply false
    alias(libs.plugins.huaweiPublish) apply false

    alias(libs.plugins.room) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.android.lint) apply false
}

buildscript {
    repositories {
        google()
        maven(url = "https://jcenter.bintray.com")
        maven(url = "https://kotlin.bintray.com/kotlinx")
        maven(url = "https://developer.huawei.com/repo/")
        gradlePluginPortal()
    }
    dependencies {
        classpath(libs.buildkonfig.gradle.plugin)
//        // NOTE: Do not place your application dependencies here; they belong
//        // in the individual module build.gradle files

        val taskName = gradle.startParameter.taskNames.toString()
        if (taskName.contains("google", true) || taskName.contains("rustore", true))
            classpath("com.google.gms:google-services:4.4.4")
        // https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-sdk-changenotes-0000001058732550
        // TODO: Apply conditionally
        if (taskName.contains("huawei", true)) {
            classpath("com.android.tools.build:gradle:9.2.0")
            classpath("com.huawei.agconnect:agcp:1.9.6.300")
        }

//        classpath(libs.androidx.navigation.safeargs)
    }
}

private fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

private fun isHuaweiModule(name: String): Boolean {
    return name.contains("huawei", true) || name.contains("hms", true)
}

tasks.withType<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask> {
    resolutionStrategy {
        componentSelection {
            all(Action<ComponentSelectionWithCurrent> {
                if (isNonStable(candidate.version)) {
                    reject("Release candidate")
                }
                if (isHuaweiModule(candidate.module)) {
                    reject("Huawei module")
                }
                if (isHuaweiModule(candidate.group)) {
                    reject("Huawei group")
                }
            })
        }
    }
    outputFormatter {
        val reporter = PlainTextReporter(project.path, revision, gradleReleaseChannel)
        exceeded.dependencies.removeAll { dependency ->
            if (dependency.group?.contains("huawei") == true) {
                current.dependencies += dependency
                true
            } else {
                false
            }
        }
        reporter.write(System.out, this)
    }
//    rejectVersionIf {
//        println("[rejectVersionIf]: $candidate")
//        isNonStable(candidate.version) || isHuaweiModule(candidate.module)
//    }
}

val storeReleaseNotesDir = layout.projectDirectory.dir("androidApp/src/google/play/release-notes")
val releaseNotesArchiveDir = layout.projectDirectory.dir("release-notes-archive")

tasks.register<ArchiveReleaseNotesTask>("archiveReleaseNotes") {
    group = "release notes"
    description = "Moves beta.txt of every locale to the archive; run just before tagging a new version line"
    notesDir = storeReleaseNotesDir
    archiveDir = releaseNotesArchiveDir
    version = provider { getVersionTag() }
}

tasks.register<CheckReleaseNotesTask>("checkReleaseNotes") {
    group = "release notes"
    description = "Fails when beta.txt is empty or left over from the previous version line"
    notesDir = storeReleaseNotesDir
    archiveDir = releaseNotesArchiveDir
    previousVersion = provider { getPreviousVersionTag(getVersionTag()) }
}
