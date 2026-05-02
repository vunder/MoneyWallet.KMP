@file:OptIn(ExperimentalSpmForKmpFeature::class)

import com.codingfeline.buildkonfig.compiler.FieldSpec
import io.github.frankois944.spmForKmp.swiftPackageConfig
import io.github.frankois944.spmForKmp.utils.ExperimentalSpmForKmpFeature
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.net.URI

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.jetbrainsKotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.buildKonfig)
    alias(libs.plugins.spmForKmp)
    alias(libs.plugins.stability.analyzer)

    alias(libs.plugins.gradleVersions)
//    alias(libs.plugins.googlePublish)
//    alias(libs.plugins.huaweiPublish)

    alias(libs.plugins.sh.measure.android.gradle) apply false

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
}

val taskName = gradle.startParameter.taskNames.toString()

fun String.runCommand(): String {
    val parts = this.split("\\s".toRegex())
    return providers.exec {
        commandLine(parts)
    }.standardOutput.asText.get().trim()
}

fun getFullVersion(): String {
    return try {
        val tagText = "git describe --tags --long".runCommand()
        println("version: $tagText")
        tagText
    } catch (ex: Exception) {
        println(ex)
        "0.0.1"
    }
}

val appVersion = getVersionTag()
val appFullVersion = getFullVersion()

fun getSemanticVersion(): String {
    try {
        val index = appFullVersion.indexOfLast { it == '-' }
        val semanticVersion = appFullVersion.take(index).replace('-', '.')
        println("SemanticVersion: $semanticVersion")
        return semanticVersion
    } catch (_: Exception) {
        return "1.0.0"
    }
}

fun getVersionCode(): Int {
    return try {
        val branchName = "git rev-parse --abbrev-ref HEAD".runCommand()
        println("branchName: $branchName")
        val codeText = "git rev-list $branchName --count".runCommand()
//        val codeText = "git rev-list master --count".runCommand()
//        val codeText = "git rev-list --all --count".runCommand()
        println("codeText: $codeText")
        if (codeText.isNotBlank()) {
            val code = Integer.parseInt(codeText)
            println("code: $code")
            code
        } else {
            1
        }
    } catch (ex: Exception) {
        println(ex)
        1
    }
}

val appVersionCode = getVersionCode()
val appVersionSemantic = getSemanticVersion()
val copyrightString = "Copyright © 2018-2026"

file("${rootDir.toPath()}/iosApp/Configuration/Version.xcconfig").outputStream()
    .use { outputStream ->
        val content =
            "APP_VERSION_SHORT = $appVersion\nAPP_VERSION = ${appVersionSemantic}\nAPP_CODE=$appVersionCode\nAPP_COPYRIGHT = $copyrightString\n"
        println("Forming iOS version variables: \n\t${content.replace("\n", "\n\t").trim()}")
        outputStream.writer(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }

fun getVersionTag(): String {
    return try {
        val tagText = "git describe --tags --abbrev=0".runCommand()
        println("tag: $tagText")
        tagText
    } catch (ex: Exception) {
        println(ex)
        "1.0"
    }
}

kotlin {
    compilerOptions {
        // To fix compilation in generated DAO files
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xexpect-actual-classes")
        freeCompilerArgs.add("-Xcontext-parameters")
    }

    androidLibrary {
        namespace = "ru.alexeystarchikov.moneywallet"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
        androidResources.enable = true
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            binaryOption("bundleId", "ru.alexeystarchikov.moneywallet")
//            binaryOption("bundleShortVersionString", appVersion)
//            binaryOption("bundleVersion", appVersionCode.toString())
            isStatic = true
            // Required when using NativeSQLiteDriver
            linkerOpts.add("-lsqlite3")
        }
        iosTarget.swiftPackageConfig(cinteropName = "cinterop") {
            minIos = libs.versions.ios.version.min.get()
            dependency {
                remotePackageVersion(
                    url = URI("https://github.com/AzureAD/microsoft-authentication-library-for-objc"),
                    products = {
                        add("MSAL", exportToKotlin = true)
                    },
                    version = "2.11.0"
                )
            }
        }
//        iosTarget.compilations {
//            val main by getting {
////                cinterops.create("cinterop")
//            }
//        }
    }
//    listOf(
//        macosArm64(),
//    ).forEach { osxTarget ->
//        osxTarget.binaries.framework {
//            baseName = "ComposeApp"
//            isStatic = true
//            // Required when using NativeSQLiteDriver
//            linkerOpts.add("-lsqlite3")
//        }
//    }
    jvm("desktop")
    // mingwX64() - windows

    sourceSets {
        val desktopMain by getting

        androidMain.dependencies {
            implementation(libs.android.material)

            //AndroidX
            implementation(libs.core.ktx)
            implementation(libs.exifinterface)
            implementation(libs.work.runtime.ktx)
            implementation(libs.biometric)
            implementation(libs.activity.ktx)
            implementation(libs.startup.runtime)

            // Kotlin
            implementation(libs.kotlinx.coroutines.android)

            // Koin (IoC)
            implementation(libs.koin.android)
            implementation(libs.koin.androidx.compose)
            implementation(libs.koin.core.coroutines)
            implementation(libs.koin.compose.viewmodel.navigation)
            implementation(libs.koin.navigation)
            implementation(libs.koin.workmanager)
//            //    implementation(libs.koin.startup)

            //To combine View and Compose
            implementation(libs.androidx.compose.ui)
            implementation(libs.androidx.activity.compose)
            // Android Studio Preview support
            implementation(libs.androidx.compose.ui.tooling.preview)

            //Glance
            implementation(libs.androidx.glance.appwidget)
//            implementation(libs.androidx.glance.material3)

            // MS Auth
            implementation(libs.msal)

            // Measure
            implementation(libs.sh.measure.android)

            // Ktor
            implementation(libs.ktor.client.okhttp)

            implementation(libs.androidx.compose.material3.adaptive.navigation)
            implementation(libs.connectivity.android)
            implementation(libs.cryptography.jdk)

            implementation(fileTree(mapOf("include" to "*.jar", "dir" to "libs")))
        }
        commonMain.dependencies {
            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.runtime.saveable)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.components.uiToolingPreview)
            implementation(libs.compose.animation)
            implementation(libs.compose.animation.graphics)
            implementation(libs.compose.material3)
            implementation(libs.compose.material3.adaptive.navigation.suite)
            implementation(libs.compose.material3.adaptive)
            implementation(libs.compose.material3.adaptive.layout)
            implementation(libs.compose.material3.adaptive.navigation)
            implementation(libs.compose.ui.backhandler)

            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)

            // Navigation
            implementation(libs.navigation.compose)
            implementation(libs.navigationevent)

            implementation(libs.datastore.preferences)

            implementation(libs.paging.common)
            implementation(libs.paging.compose)

            // Koin (IoC)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Third-party
            implementation(libs.compose.calendar)
            implementation(libs.reorderable) // Compose reorder
            implementation(libs.koalaplot.core)
            implementation(libs.humanReadable)
            implementation(libs.kotlin.ksoup)
            implementation(libs.dotmimsync)
            implementation(libs.urlencoder)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.connectivity.core)
            implementation(libs.cryptography.core)
            implementation(libs.csv)
            implementation(libs.coil.compose)

            // Ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.encoding)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.connectivity.http)
            implementation(libs.msal4j)
            implementation(libs.cryptography.jdk)
            implementation(libs.jSystemThemeDetector)

            implementation(fileTree(mapOf("include" to "*.jar", "dir" to "libs")))
        }
        appleMain.dependencies {
            implementation(libs.cryptography.apple)
            // or openssl3 provider with better algorithms coverage and other native targets support
            // implementation("dev.whyoleg.cryptography:cryptography-provider-openssl3-prebuilt:0.4.0")
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.connectivity.device)
        }
        commonTest {
            dependencies {
                implementation(libs.test.kotlin)
                implementation(libs.test.coroutines)
                implementation(libs.test.ktor.client)
                implementation(libs.test.turbine)
                // For ui tests
//            @OptIn(ExperimentalComposeLibrary::class)
//            implementation(compose.uiTest)
            }
        }
    }
}

//android {
//    namespace = "ru.alexeystarchikov.moneywallet"
//    compileSdk = libs.versions.android.compileSdk.get().toInt()
//
//    defaultConfig {
//        applicationId = "ru.alexeystarchikov.moneywallet"
//        minSdk = libs.versions.android.minSdk.get().toInt()
//        targetSdk = libs.versions.android.targetSdk.get().toInt()
//        compileSdk = libs.versions.android.compileSdk.get().toInt()
//        versionCode = appVersionCode
//        versionName = appFullVersion
//
//        // For ui tests
////        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
//    }
//
//}

buildkonfig {
    packageName = "ru.alexeystarchikov.moneywallet"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "APPLICATION_ID", "ru.alexeystarchikov.moneywallet")
        buildConfigField(FieldSpec.Type.STRING, "VERSION_NAME", appFullVersion)
        buildConfigField(FieldSpec.Type.INT, "VERSION_CODE", appVersionCode.toString())
        /*
        For DEBUG value
        https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.native/-platform/is-debug-binary.html
            if (Platform.isDebugBinary) {
                println("hello")
            }
         */

        val fnsClientSecret = project.properties["FnsClientSecret"] as? String
        val yandexClientId = project.properties["YANDEX_CLIENT_ID"] as? String
        val yandexClientSecret = project.properties["YANDEX_CLIENT_SECRET"] as? String
        val msalClientId = project.properties["MSAL_CLIENT_ID"] as? String

        buildConfigField(FieldSpec.Type.STRING, "ShortVersion", appVersion)
        buildConfigField(FieldSpec.Type.STRING, "FullVersion", appFullVersion)
        buildConfigField(FieldSpec.Type.STRING, "FnsClientSecret", fnsClientSecret)
        buildConfigField(FieldSpec.Type.STRING, "AppCopyright", copyrightString)

        buildConfigField(FieldSpec.Type.STRING, "MSAL_CLIENT_ID", msalClientId)
        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_ID", yandexClientId)
        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_SECRET", yandexClientSecret)

        val isDebugTask = taskName.isBlank() || !taskName.contains("release", true)
        println("${taskName}isDebugTask=$isDebugTask")
        buildConfigField(FieldSpec.Type.BOOLEAN, "IS_DEBUG_GRADLE_TASK", isDebugTask.toString())
    }

    targetConfigs {
//        // this name should be the same as target names you specified
//        create("android") {
//        }
        create("desktop") {
            val url = project.properties.getOrDefault("MEASURE_API_URL", "") as String
            val key = project.properties.getOrDefault("MEASURE_DESKTOP_KEY", "") as String
            buildConfigField(FieldSpec.Type.STRING, "MEASURE_URL", url)
            buildConfigField(FieldSpec.Type.STRING, "MEASURE_KEY", key)
        }
    }
//    targetConfigs {
////        // this name should be the same as target names you specified
//        create("android") {
//        }
//    }
}

dependencies {
    commonMainImplementation(project(":core"))
    commonMainImplementation(project(":database"))
    commonMainImplementation(project(":uikit"))
    commonMainImplementation(project(":locationkit"))
    commonMainImplementation(project(":transactions-kit"))
    commonMainImplementation(project(":preferences"))
    commonMainImplementation(project(":loanCalculator"))
    commonMainImplementation(project(":projection"))
    commonMainImplementation(project(":map"))
    commonMainImplementation(project(":currencies"))
}

compose.desktop {
    application {
        mainClass = "ru.alexeystarchikov.moneywallet.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            includeAllModules = true
            packageName = "Money Wallet"
            packageVersion = appVersionSemantic
            copyright = copyrightString
            vendor = "Aleksei Starchikov"

            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))

            linux {
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.webp"))
            }
            macOS {
                bundleID = "ru.alexeystarchikov.moneywallet"
                packageBuildVersion = appVersionCode.toString()
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.icns"))
                jvmArgs("-Dapple.awt.application.name=Money Wallet")
                dockName = "Money Wallet"
                infoPlist {
                    extraKeysRawXml = """
                        <key>CFBundleDisplayName</key>
                        <string>Money Wallet</string>
                        <key>LSUIElement</key>
                        <false/>
                        <key>CFBundleURLTypes</key>
                        <array>
                            <dict>
                                <key>CFBundleURLSchemes</key>
                                <array>
                                    <string>mwapp</string>
                                </array>
                            </dict>
                        </array>
                        <key>NSContactsUsageDescription</key>
                        <string>So the user can select payment contact&apos;s name from the existing address book</string>
                        <key>NSLocationWhenInUseUsageDescription</key>
                        <string>So the user can add information at what place the payment was made</string>
                        <key>NSLocationUsageDescription</key>
                        <string>So the user can add information at what place the payment was made</string>
                        <key>NSFaceIDUsageDescription</key>
                        <string>So the user can restrict access to the app</string>
                        <key>NSUserTrackingUsageDescription</key>
                        <string>Collect app usage to improve user experience</string>
                        <key>CFBundleIdentifier</key>
                        <string>ru.alexeystarchikov.moneywallet</string>
                        <key>CFBundleShortVersionString</key>
                        <string>$appVersionSemantic</string>
                        <key>CFBundleVersion</key>
                        <string>$appVersionCode</string>
                        <key>NSHumanReadableCopyright</key>
                        <string>$copyrightString</string>
                        """.trimIndent()
                }
            }
            windows {
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.webp"))
            }

            buildTypes.release.proguard {
                isEnabled = false
            }
        }
    }
}

play {
    enabled.set(false)
//    track.set("alpha")
    track.set("beta")
    defaultToAppBundles.set(true)
    releaseStatus.set(com.github.triplet.gradle.androidpublisher.ReleaseStatus.COMPLETED)
    serviceAccountCredentials.set(file("google-play-builds-upload-key.json"))
    releaseName.set("$appVersionCode ($appFullVersion)")
}

huaweiPublish {
    instances {
        create("huaweiRelease") {
            credentialsPath = file("huawei-appgallery-builds-upload-key.json").path
            buildFormat = ru.cian.huawei.publish.BuildFormat.AAB
            deployType = ru.cian.huawei.publish.DeployType.DRAFT // confirm manually
            val localeOverride = mapOf(
                "am" to "am-ET",
                "gu" to "gu_IN",
                "iw-IL" to "he_IL",
                "kn-IN" to "kn_IN",
                "ml-IN" to "ml_IN",
                "mn-MN" to "mn_MN",
                "mr-IN" to "mr_IN",
                "ta-IN" to "ta_IN",
                "te-IN" to "te_IN",
            )
            val files = fileTree(
                mapOf(
                    "dir" to "${rootDir.toPath()}/composeApp/src/google/play/release-notes",
                    "include" to "**/beta.txt"
                )
            )
            releaseNotes = ru.cian.huawei.publish.ReleaseNotesExtension(
                descriptions = files.map { file ->
                    val path = file.path
                    val locale = file.parentFile.name
                    ru.cian.huawei.publish.ReleaseNote(
                        lang = localeOverride[locale] ?: locale,
                        filePath = path
                    )
                },
                removeHtmlTags = false
            )
        }
    }
}
