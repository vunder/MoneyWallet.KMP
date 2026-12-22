plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
    }

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    android {
        namespace = "ru.alexeystarchikov.moneywallet.uikit"
        minSdk = libs.versions.android.minSdk.get().toInt()
        compileSdk = libs.versions.android.compileSdk.get().toInt()

        androidResources.enable = true

        withHostTest {
            isReturnDefaultValues = true
        }
    }

    // For iOS targets, this is also where you should
    // configure native binary output. For more information, see:
    // https://kotlinlang.org/docs/multiplatform-build-native-binaries.html#build-xcframeworks

    // A step-by-step guide on how to include this library in an XCode
    // project can be found here:
    // https://developer.android.com/kotlin/multiplatform/migrate
    val xcfName = "uikitKit"

    jvm("desktop")

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = xcfName
        }
    }
    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        val desktopMain = getByName("desktopMain")

        commonMain {
            dependencies {
                implementation(project(":core"))
                implementation(libs.kotlin.stdlib)
                // Add KMP dependencies here
                api(libs.compose.runtime)
//                api(libs.compose.runtime.saveable)
                api(libs.compose.foundation)
                api(libs.compose.ui)
                api(libs.compose.components.resources)
                api(libs.compose.components.uiToolingPreview)
//                api(libs.compose.animation)
//                api(libs.compose.animation.graphics)
                api(libs.compose.material3)
//                api(libs.compose.material3.adaptive.navigation.suite)
                api(libs.compose.material3.adaptive)
                implementation(libs.lifecycle.viewmodel.compose)
                implementation(libs.navigation3)
                implementation(libs.compose.material3.adaptive.navigation3)
//                api(libs.compose.material3.adaptive.layout)
//                api(libs.compose.material3.adaptive.navigation)
//                api(libs.compose.ui.backhandler)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.test.kotlin)
                implementation(libs.test.compose.uiTest)
            }
        }

        getByName("desktopTest").dependencies {
            implementation(compose.desktop.currentOs)
        }

        androidMain {
            dependencies {
                // Add Android-specific dependencies here. Note that this source set depends on
                // commonMain by default and will correctly pull the Android artifacts of any KMP
                // dependencies declared in commonMain.

                implementation(libs.android.material)

                //Glance
//                implementation(libs.androidx.glance.appwidget)
                implementation(libs.androidx.glance.material3)
                // Required by Android Studio Compose Preview runtime (ComposeViewAdapter)
                implementation(libs.androidx.compose.ui.tooling)
            }
        }

        iosMain {
            dependencies {
                // Add iOS-specific dependencies here. This a source set created by Kotlin Gradle
                // Plugin (KGP) that each specific iOS target (e.g., iosX64) depends on as
                // part of KMP’s default source set hierarchy. Note that this source set depends
                // on common by default and will correctly pull the iOS artifacts of any
                // KMP dependencies declared in commonMain.
            }
        }

        desktopMain.dependencies {
//            implementation(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    publicResClass = true
}

tasks.withType<Test>().configureEach {
    if (name.contains("AndroidHostTest")) {
        filter {
            excludeTestsMatching("*UITest")
        }
    }
}
