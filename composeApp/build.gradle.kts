import com.codingfeline.buildkonfig.compiler.FieldSpec
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

//    alias(libs.plugins.jetbrainsKotlin)
    alias(libs.plugins.jetbrainsKotlinParcelize)
    alias(libs.plugins.jetbrainsKotlinSerialization)
    id("kotlin-parcelize")
//    id("androidx.navigation.safeargs")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.buildKonfig)
    alias(libs.plugins.spmForKmp)
    alias(libs.plugins.composeHotReload)

    alias(libs.plugins.gradleVersions)
    alias(libs.plugins.googlePublish)
    alias(libs.plugins.huaweiPublish)

    alias(libs.plugins.composeInvestigator) apply false

    alias(libs.plugins.sh.measure.android.gradle) apply false

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
}

val taskName = gradle.startParameter.taskNames.toString()
if (taskName.contains("google", true) || taskName.contains("rustore", true)) {
//    apply<com.google.gms.googleservices.GoogleServicesPlugin>()
    apply(plugin = "com.google.gms.google-services")
}

if (taskName.contains("huawei", true)) {
//    apply<com.huawei.agconnect.agcp.AGCPlugin>()
    apply(plugin = "com.huawei.agconnect")
//    agcp {
//        enableAPMS true
//    }
}

fun String.runCommand(workingDir: File = file("./")): String {
    val parts = this.split("\\s".toRegex())
    val process = ProcessBuilder(*parts.toTypedArray())
        .directory(workingDir)
        .redirectOutput(ProcessBuilder.Redirect.PIPE)
        .redirectError(ProcessBuilder.Redirect.PIPE)
        .start()

    process.waitFor(1, TimeUnit.MINUTES)
    return process.inputStream.bufferedReader().readText().trim()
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

fun getFullDesktopVersion(): String {
    try {
        val index = appFullVersion.indexOfLast { it == '-' }
        val desktopVersion = appFullVersion.substring(0, index).replace('-', '.')
        println("desktopVersion: $desktopVersion")
        return desktopVersion
    } catch (_: Exception) {
        return "1.0.0"
    }
}

fun getVersionCode(): Int {
    return try {
        val branchName = "git rev-parse --abbrev-ref HEAD".runCommand().trim()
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

file("${rootDir.toPath()}/iosApp/Configuration/Version.xcconfig").outputStream()
    .use { outputStream ->
        outputStream.writer(Charsets.UTF_8).use { writer ->
            writer.write("APP_VERSION = $appVersion\nAPP_VERSION_CODE = $appVersionCode\n")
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
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_18)
            // For ui tests
//            @OptIn(ExperimentalKotlinGradlePluginApi::class)
//            instrumentedTestVariant.sourceSetTree.set(KotlinSourceSetTree.test)
        }
    }

    listOf(
        iosX64(),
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
        iosTarget.compilations {
            val main by getting {
                cinterops.create("cinterop")
            }
        }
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

            implementation(libs.androidx.activity.compose)

            //AndroidX
            implementation(libs.core.ktx)
            implementation(libs.exifinterface)
            implementation(libs.work.runtime.ktx)
            implementation(libs.biometric)
            implementation(libs.activity.ktx)
            implementation(libs.startup.runtime)

            // Kotlin
//            implementation(libs.kotlin.stdlib.jdk8)
//            implementation(libs.kotlinx.coroutines.core)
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
            // Tracing
            //    debugImplementation("androidx.compose.runtime:runtime-tracing:1.0.0-alpha04")

            //Glance
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.glance.material3)

            // MS Auth
            implementation(libs.msal)

            //AppCenter
            implementation(libs.appcenter.analytics)
            implementation(libs.appcenter.crashes)

            // Measure
            implementation(libs.sh.measure.android)

            // Ktor
            implementation(libs.ktor.client.okhttp)

            implementation(libs.paging.android)
            implementation(libs.androidx.compose.material3.adaptive.navigation)
            implementation(libs.connectivity.android)
            implementation(libs.cryptography.jdk)
        }
        commonMain.dependencies {
            // Compose
            implementation(compose.runtime)
            implementation(compose.runtimeSaveable)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.material3AdaptiveNavigationSuite)
            implementation(compose.animation)
            implementation(compose.animationGraphics)

            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.savedstate)
            implementation(libs.lifecycle.runtime.compose)

            implementation(libs.navigation.compose)

            api(libs.datastore.preferences)

            implementation(libs.paging.multiplatform.common)
            implementation(libs.paging.multiplatform.compose.common)

            // Kotlin
//            implementation(libs.kotlin.stdlib.jdk8)
//            implementation(libs.kotlinx.coroutines.core)
//            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.jetbrains.serialization.core)
            implementation(libs.jetbrains.serialization.json)
//            implementation(libs.jetbrains.serialization.core.jvm)

            // Koin (IoC)
            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Compose
//            implementation(libs.constraintlayout) // KMP constraintlayout, but not compatible with RuStore since it has from Android's Constraintlayout
            implementation(libs.compose.material3.adaptive)
            implementation(libs.compose.material3.adaptive.layout)
            implementation(libs.compose.material3.adaptive.navigation)
            implementation(libs.compose.ui.backhandler)

            implementation(libs.room.runtime)
            implementation(libs.room.paging)
            implementation(libs.sqlite.bundled)

            // Third-party
            implementation(libs.kotlin.bignum)
            implementation(libs.kotlin.bignum.serialization)
            implementation(libs.kotlinx.datetime)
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
            implementation(libs.androidx.compose.material3.adaptive.navigation)
            implementation(libs.connectivity.http)
            implementation(libs.msal4j)
            implementation(libs.cryptography.jdk)
            implementation(libs.jxmapviewer2)
            implementation(libs.constraintlayout.kmp) // KMP constraintlayout, but not compatible with RuStore since it has from Android's Constraintlayout
        }
        appleMain.dependencies {
            implementation(libs.cryptography.apple)
            // or openssl3 provider with better algorithms coverage and other native targets support
            // implementation("dev.whyoleg.cryptography:cryptography-provider-openssl3-prebuilt:0.4.0")
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.paging.uikit)
            implementation(libs.connectivity.device)
            implementation(libs.constraintlayout.kmp) // KMP constraintlayout, but not compatible with RuStore since it has from Android's Constraintlayout
        }
        commonTest {
            resources.srcDirs("$projectDir/schemas")
            dependencies {
                implementation(libs.test.kotlin)
                implementation(libs.test.coroutines)
                implementation(libs.test.ktor.client)
                // For ui tests
//            @OptIn(ExperimentalComposeLibrary::class)
//            implementation(compose.uiTest)
            }
        }
    }
}

swiftPackageConfig {
    create("cinterop") {
        minIos = "15.0"
        dependency {
            remotePackageVersion(
                url = URI("https://github.com/AzureAD/microsoft-authentication-library-for-objc"),
                products = {
                    add("MSAL", exportToKotlin = true)
                },
                version = "2.3.0"
            )
//            remotePackageVersion(
//                url = URI("https://github.com/microsoft/appcenter-sdk-apple"),
//                products = {
//                    add("AppCenterAnalytics", "AppCenterCrashes", exportToKotlin = true)
//                },
//                version = "5.0.6"
//            )
        }
    }
}

android {
    namespace = "ru.alexeystarchikov.moneywallet"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "ru.alexeystarchikov.moneywallet"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appFullVersion

        // For ui tests
//        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    packaging {
        jniLibs {
            excludes += listOf("repackage/**", "META-INF/maven/**", "META-INF/maven/**")
            // Unable to strip the following libraries, packaging them as they are:
            keepDebugSymbols += listOf(
                "**/libandroidx.graphics.path.so",
                "**/libdatastore_shared_counter.so",
                "**/libmeasure-ndk.so",
                "**/libsqliteJni.so",
            )
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += listOf(
                "repackage/**",
                "LICENSE.md",
                "LICENSE-notice.md",
                "LICENSE.txt",
                "NOTICE.md",
                "NOTICE.txt",
                "META-INF/LICENSE",
                "META-INF/LICENSE.md",
                "META-INF/LICENSE-notice.md",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.md",
                "META-INF/NOTICE.txt",
                "META-INF/maven/**",
                "META-INF/DEPENDENCIES",
                "META-INF/maven/**"
            )
        }
    }
    buildFeatures {
        buildConfig = true
    }
    signingConfigs {
        create("release") {
            storeFile = file(project.properties["RELEASE_STORE_FILE"] as String)
            storePassword = project.properties["RELEASE_STORE_PASSWORD"] as String
            keyAlias = project.properties["RELEASE_KEY_ALIAS"] as String
            keyPassword = project.properties["RELEASE_KEY_PASSWORD"] as String

            enableV2Signing = true
        }
    }
    sourceSets {
        create("google").apply {
            java.srcDirs("src/android-google/kotlin")
            manifest.srcFile("src/android-google/AndroidManifest.xml")
        }
        create("huawei").apply {
            java.srcDirs("src/android-huawei/kotlin")
            manifest.srcFile("src/android-huawei/AndroidManifest.xml")
        }
        create("rustore").apply {
            java.srcDirs("src/android-rustore/kotlin")
            manifest.srcFile("src/android-rustore/AndroidManifest.xml")
        }
    }

    flavorDimensions += "store"
    productFlavors {
        val googleMapsApiKey = project.properties["GOOGLE_MAPS_API_KEY"] as String

        create("google") {
            isDefault = true
            dimension = "store"
            buildConfigField("String", "MapsApiKey", "\"$googleMapsApiKey\"")
            resValue("string", "maps_api_key", googleMapsApiKey)
        }
        create("huawei") {
            dimension = "store"
        }
        create("rustore") {
            dimension = "store"
            val consoleApplicationId =
                project.properties["RU_STORE_CONSOLE_APPLICATION_ID"] as String
            buildConfigField("String", "MapsApiKey", "\"$googleMapsApiKey\"")
            resValue("string", "maps_api_key", googleMapsApiKey)
            resValue("string", "CONSOLE_APPLICATION_ID", consoleApplicationId)
        }
    }
    buildTypes {
        all {
            val appCenterSecret = project.properties["APP_CENTER_SECRET"] as String
            val fnsClientSecret = project.properties["FnsClientSecret"] as String

            buildConfigField("String", "AppCenterSecret", "\"$appCenterSecret\"")
            buildConfigField("String", "ShortVersion", "\"$appVersion\"")
            buildConfigField("String", "FnsClientSecret", "\"$fnsClientSecret\"")
            resValue("string", "full_version", appFullVersion)
            resValue("string", "short_version", appVersion)
            resValue("string", "app_copyright", "Copyright © 2018-2025")

            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android.txt"),
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        getByName("debug") {
            isDebuggable = true
        }
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            isCrunchPngs = false
        }
        // Configuring release uploads
        playConfigs {
            create("google") {
                enabled.set(true)
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_18
        targetCompatibility = JavaVersion.VERSION_18
        isCoreLibraryDesugaringEnabled = true
    }
    composeCompiler {
        if (project.findProperty("composeCompilerReports") == "true") {
            reportsDestination = layout.buildDirectory.dir("compose_compiler")
            metricsDestination = layout.buildDirectory.dir("compose_compiler")
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    lint {
        disable.add("NullSafeMutableLiveData")
    }
}

room {
    schemaDirectory("$projectDir/schemas")
    generateKotlin = true
}

buildkonfig {
    packageName = "ru.alexeystarchikov.moneywallet"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "APPLICATION_ID", "ru.alexeystarchikov.moneywallet")
        buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "google")
        buildConfigField(FieldSpec.Type.STRING, "VERSION_NAME", appFullVersion)
        buildConfigField(FieldSpec.Type.INT, "VERSION_CODE", appVersionCode.toString())
        /*
        For DEBUG value
        https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.native/-platform/is-debug-binary.html
            if (Platform.isDebugBinary) {
                println("hello")
            }
         */

        val appCenterSecret = project.properties["APP_CENTER_SECRET"] as String
        val fnsClientSecret = project.properties["FnsClientSecret"] as String
        val yandexClientId = project.properties["YANDEX_CLIENT_ID"] as String
        val yandexClientSecret = project.properties["YANDEX_CLIENT_SECRET"] as String

        buildConfigField(FieldSpec.Type.STRING, "AppCenterSecret", appCenterSecret)
        buildConfigField(FieldSpec.Type.STRING, "ShortVersion", appVersion)
        buildConfigField(FieldSpec.Type.STRING, "FullVersion", appFullVersion)
        buildConfigField(FieldSpec.Type.STRING, "FnsClientSecret", fnsClientSecret)
        buildConfigField(FieldSpec.Type.STRING, "AppCopyright", "Copyright © 2018-2025")

        // Google
        val googleMapsApiKey = project.properties["GOOGLE_MAPS_API_KEY"] as String
        buildConfigField(FieldSpec.Type.STRING, "MapsApiKey", googleMapsApiKey)

        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_ID", yandexClientId)
        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_SECRET", yandexClientSecret)
    }

    targetConfigs {
//        val appCenterSecretIOS = project.properties["APP_CENTER_SECRET_IOS"] as String
//        // this name should be the same as target names you specified
//        android {
//            buildConfigField 'STRING', 'name2', 'value2'
//            buildConfigField 'STRING', 'nullableField', 'NonNull-value', nullable: true
//        }
//
        create("iosX64") {
            buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "ios")
//            buildConfigField(FieldSpec.Type.STRING, "AppCenterSecret", appCenterSecretIOS)
        }
        create("iosArm64") {
            buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "ios")
//            buildConfigField(FieldSpec.Type.STRING, "AppCenterSecret", appCenterSecretIOS)
        }
        create("iosSimulatorArm64") {
            buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "ios")
//            buildConfigField(FieldSpec.Type.STRING, "AppCenterSecret", appCenterSecretIOS)
        }

//        create("macosArm64") {
//            buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "osx")
//        }

        create("desktop") {
            buildConfigField(FieldSpec.Type.STRING, "FLAVOR", "jvm")
        }
    }
}

val googleImplementation by configurations
val huaweiImplementation by configurations
val rustoreImplementation by configurations

dependencies {
    commonMainImplementation(project(":core"))
    commonMainImplementation(project(":database"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    // For ui tests
//    androidTestImplementation(libs.ui.test.junit4.android)
//    debugImplementation(libs.ui.test.manifest)

    implementation(libs.test.mokkery.gradle)
    debugImplementation(compose.uiTooling)

    // Android
    add("kspAndroid", libs.room.compiler)
    // Mac
//    add("kspMacosX64", libs.room.compiler)
//    add("kspMacosArm64", libs.room.compiler)
    // iOS
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspIosX64", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    // JVM (Desktop)
//    add("kspJvm", libs.room.compiler)
    add("kspDesktop", libs.room.compiler)

    //Google
    googleImplementation(libs.play.services.base)
    googleImplementation(libs.play.services.maps)
    googleImplementation(libs.play.services.basement)
    googleImplementation(libs.play.services.location)
    googleImplementation(libs.billingclient.billing.ktx)
    googleImplementation(libs.play.services.code.scanner)
    googleImplementation(libs.play.app.update.ktx)
    googleImplementation(libs.play.review.ktx)
    googleImplementation(libs.maps.compose)
    googleImplementation(libs.maps.compose.util)
    googleImplementation(libs.constraintlayout.kmp) // KMP constraintlayout, but not compatible with RuStore since it has from Android's Constraintlayout
    //RuStore
    rustoreImplementation(libs.rustore.billingclient)
    rustoreImplementation(libs.rustore.review)
    rustoreImplementation(libs.play.services.code.scanner)
    rustoreImplementation(libs.play.services.maps)
    rustoreImplementation(libs.play.services.location)
    rustoreImplementation(libs.rustore.appupdate)
    rustoreImplementation(libs.maps.compose)
    rustoreImplementation(libs.maps.compose.util)
    rustoreImplementation(libs.constraintlayout.android)
    //HMS
    //https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/hmssdk-kit-0000001050042513
    huaweiImplementation(libs.hms.location)
    huaweiImplementation(libs.hms.maps)
    huaweiImplementation(libs.hms.maps.basic)
    huaweiImplementation(libs.hms.iap)
    // Check for app Updates (https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/appgallerykit-change-history-0000001055681410)
    huaweiImplementation(libs.hms.appservice)
    huaweiImplementation(libs.hms.scanplus)
    huaweiImplementation(libs.constraintlayout.kmp) // KMP constraintlayout, but not compatible with RuStore since it has from Android's Constraintlayout
}

compose.desktop {
    application {
        mainClass = "ru.alexeystarchikov.moneywallet.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            includeAllModules = true
            packageName = "Money Wallet"
            packageVersion = getFullDesktopVersion()
            copyright = "Copyright © 2018-2025"
            vendor = "Aleksei Starchikov"

            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))

            linux {
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.webp"))
            }
            macOS {
                packageBuildVersion = appVersionCode.toString()
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.webp"))
                jvmArgs("-Dapple.awt.application.name=Money Wallet")
                dockName = "Money Wallet"
                infoPlist {
                    extraKeysRawXml = """
                        <key>CFBundleDisplayName</key>
                        <string>Money Wallet</string>
                        <key>LSUIElement</key>
                        <string>true</string>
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
                        <key>CFBundleIdentifier</key>
                        <string>ru.alexeystarchikov.moneywallet</string>
                        <key>CFBundleShortVersionString</key>
                        <string>$appVersion</string>
                        <key>CFBundleVersion</key>
                        <string>$appVersionCode</string>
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
    track.set("alpha")
//    track.set("beta")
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
                    "dir" to "${rootDir.toPath()}/composeApp/src/android-google/play/release-notes",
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
