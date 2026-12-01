plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.jetbrainsKotlinSerialization)

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
}

kotlin {
    compilerOptions {
        // To fix compilation in generated DAO files
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    android {
        namespace = "ru.alexeystarchikov.moneywallet.currencies"
        minSdk = libs.versions.android.minSdk.get().toInt()
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 } // CMP 1.13 needs 37.1
        }

        androidResources.enable = true

        withHostTest {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
        }
    }

    // For iOS targets, this is also where you should
    // configure native binary output. For more information, see:
    // https://kotlinlang.org/docs/multiplatform-build-native-binaries.html#build-xcframeworks

    // A step-by-step guide on how to include this library in an XCode
    // project can be found here:
    // https://developer.android.com/kotlin/multiplatform/migrate
    val xcfName = "currenciesKit"

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = xcfName
        }
    }

    jvm("desktop")

    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        val desktopMain = getByName("desktopMain")

        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                // Compose
                implementation(libs.compose.components.resources)
                implementation(libs.compose.components.uiToolingPreview)
                implementation(libs.compose.material3.adaptive)

                implementation(libs.lifecycle.viewmodel.compose)
                implementation(libs.datastore.preferences)
                implementation(libs.jetbrains.serialization.json)

                implementation(libs.navigation3.runtime)

                implementation(libs.koin.core)
                implementation(libs.koin.compose.viewmodel)

                implementation(libs.ktor.client.core)

                // Third-party
                implementation(libs.kotlinx.datetime)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.test.kotlin)
                implementation(libs.test.coroutines)
                implementation(libs.test.turbine)
                implementation(libs.test.compose.uiTest)
            }
        }

        androidMain {
            dependencies {
                // Add Android-specific dependencies here. Note that this source set depends on
                // commonMain by default and will correctly pull the Android artifacts of any KMP
                // dependencies declared in commonMain.
            }
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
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
    }
}

dependencies {
    commonMainImplementation(project(":core"))
    commonMainImplementation(project(":database"))
    commonMainImplementation(project(":preferences"))
    commonMainImplementation(project(":uikit"))
    commonMainImplementation(project(":transactions-kit"))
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
