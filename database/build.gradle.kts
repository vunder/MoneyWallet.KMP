import com.codingfeline.buildkonfig.compiler.FieldSpec

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.jetbrainsKotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.buildKonfig)

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
}

kotlin {
    compilerOptions {
        // To fix compilation in generated DAO files
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    android {
        namespace = "ru.alexeystarchikov.moneywallet.database"
        minSdk = libs.versions.android.minSdk.get().toInt()
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 } // CMP 1.13 needs 37.1
        }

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
    val xcfName = "databaseKit"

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

                api(libs.room.runtime)
                implementation(libs.room.paging)
                api(libs.sqlite.bundled)

                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.components.resources)

                implementation(libs.kotlinx.io)

                // Third-party
            }
        }

        commonTest {
            resources.srcDirs("$projectDir/schemas")
            dependencies {
                implementation(libs.test.kotlin)
            }
        }

        androidMain {
            dependencies {
                // Add Android-specific dependencies here. Note that this source set depends on
                // commonMain by default and will correctly pull the Android artifacts of any KMP
                // dependencies declared in commonMain.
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

        }
    }

}

buildkonfig {
    packageName = "ru.alexeystarchikov.moneywallet.database"

    defaultConfigs {
        val taskName = gradle.startParameter.taskNames.toString()
        val isDebugTask = taskName.isBlank() || !taskName.contains("release", true)
        println("${taskName}isDebugTask=$isDebugTask")
        buildConfigField(FieldSpec.Type.BOOLEAN, "IS_DEBUG_GRADLE_TASK", isDebugTask.toString())
    }
}

dependencies {
    commonMainImplementation(project(":core"))

//    implementation(libs.test.mokkery.gradle)
    // Android
    add("kspAndroid", libs.room.compiler)
    // iOS
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    // JVM (Desktop)
    add("kspDesktop", libs.room.compiler)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

lint {
    lintConfig = file("lint.xml")
    // Room 3 alpha generates code that uses @RestrictTo(LIBRARY_GROUP_PREFIX) internal APIs.
    disable += "RestrictedApi"
}
