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
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "ru.alexeystarchikov.moneywallet.reports"
        minSdk = libs.versions.android.minSdk.get().toInt()
        compileSdk = libs.versions.android.compileSdk.get().toInt()

        androidResources.enable = true

        withHostTest {
            isReturnDefaultValues = true
        }
    }

    val xcfName = "reportsKit"

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = xcfName
        }
    }

    jvm("desktop")

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                implementation(libs.compose.components.resources)
                implementation(libs.compose.components.uiToolingPreview)
                implementation(libs.compose.material3.adaptive)
                implementation(libs.compose.material3.adaptive.layout)
                implementation(libs.compose.material3.adaptive.navigation)

                implementation(libs.lifecycle.viewmodel.compose)
                implementation(libs.lifecycle.runtime.compose)
                implementation(libs.kotlinx.coroutines.core)

                implementation(libs.navigation.compose)
                implementation(libs.navigation3.runtime)
                implementation(libs.navigationevent)

                implementation(libs.koin.core)
                implementation(libs.koin.compose.viewmodel)
                implementation(libs.koin.compose.viewmodel.navigation)

                implementation(libs.datastore.preferences)
                implementation(libs.paging.common)
                implementation(libs.paging.compose)
                implementation(libs.compose.ui.backhandler)
                implementation(libs.reorderable)

                implementation(libs.koalaplot.core)
                implementation(libs.humanReadable)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.test.kotlin)
                implementation(libs.test.coroutines)
                implementation(libs.test.ktor.client)
                implementation(libs.test.turbine)
                implementation(libs.kotlinx.resources)
                implementation(libs.room.testing)
                implementation(libs.test.compose.uiTest)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.core.ktx)
                implementation(libs.work.runtime.ktx)
                implementation(libs.koin.workmanager)
                implementation(libs.androidx.glance.appwidget)
                implementation(libs.androidx.appcompat)
                implementation(libs.androidx.activity.compose)
                // Required by Android Studio Compose Preview runtime (ComposeViewAdapter)
                implementation(libs.androidx.compose.ui.tooling)
            }
        }
    }
}

dependencies {
    commonMainImplementation(project(":core"))
    commonMainImplementation(project(":database"))
    commonMainImplementation(project(":preferences"))
    commonMainImplementation(project(":uikit"))
    commonMainImplementation(project(":currencies"))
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
