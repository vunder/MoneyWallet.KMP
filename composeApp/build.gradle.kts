import com.codingfeline.buildkonfig.compiler.FieldSpec
import io.github.frankois944.spmForKmp.swiftPackageConfig
import org.gradle.kotlin.dsl.support.serviceOf
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.net.URI

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.android.kotlin.multiplatform.library)

    alias(libs.plugins.jetbrainsKotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.buildKonfig)
    alias(libs.plugins.spmForKmp)
    alias(libs.plugins.stability.analyzer)

    alias(libs.plugins.gradleVersions)

    alias(libs.plugins.test.kover)
    alias(libs.plugins.test.mokkery)
    alias(libs.plugins.kotlinx.resources)
}

val appVersionCode = getVersionCode()
val appVersion = getVersionTag()
val appFullVersion = getFullVersion()
val appVersionSemantic = getSemanticVersion()

file("${rootDir.toPath()}/iosApp/Configuration/Version.xcconfig").outputStream()
    .use { outputStream ->
        val content =
            "APP_VERSION_SHORT = $appVersion\nAPP_VERSION = ${appVersionSemantic}\nAPP_CODE=$appVersionCode\nAPP_COPYRIGHT = $copyrightString\n"
        println("Forming iOS version variables: \n\t${content.replace("\n", "\n\t").trim()}")
        outputStream.writer(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }

val generateReleaseNotes = tasks.register<GenerateReleaseNotesTask>("generateReleaseNotes") {
    notesDir = rootProject.layout.projectDirectory.dir(STORE_RELEASE_NOTES_PATH)
    archiveDir = rootProject.layout.projectDirectory.dir(RELEASE_NOTES_ARCHIVE_PATH)
    version = appVersion
    outputDir = layout.buildDirectory.dir("generated/releaseNotes/commonMain/kotlin")
}

kotlin {
    sourceSets.commonMain {
        kotlin.srcDir(generateReleaseNotes)
    }

    compilerOptions {
        // To fix compilation in generated DAO files
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "ru.alexeystarchikov.moneywallet"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
        androidResources.enable = true

        withHostTest {
            isReturnDefaultValues = true
        }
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
                    version = "2.19.2"
                )
                remotePackageVersion(
                    url = URI("https://github.com/jmcnamara/libxlsxwriter"),
                    products = {
                        add("libxlsxwriter", exportToKotlin = true)
                    },
                    version = "1.2.4"
                )
            }
        }
//        iosTarget.compilations {
//            val main = getByName("main") {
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
        val desktopMain = getByName("desktopMain")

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
            implementation(libs.koin.workmanager)

            //To combine View and Compose
            implementation(libs.androidx.compose.ui)
            implementation(libs.androidx.activity.compose)
            // Android Studio Preview support
            implementation(libs.androidx.compose.ui.tooling)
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
            // poi-ooxml-lite 6.x strips nest hosts that D8 needs; use the full schemas on Android
            implementation("org.apache.poi:poi-ooxml:${libs.versions.poi.get()}") { exclude(group = "org.apache.poi", module = "poi-ooxml-lite") }
            implementation(libs.poi.ooxml.full)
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
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3)
            implementation(libs.compose.material3.adaptive.navigation3)
            implementation(libs.lifecycle.viewmodel.navigation3)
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
            implementation(libs.humanReadable)
            implementation(libs.kotlin.ksoup)
            implementation(libs.dotmimsync)
            implementation(libs.urlencoder)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.connectivity.core)
            implementation(libs.cryptography.core)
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
            implementation(libs.poi.ooxml)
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
                implementation(libs.kotlinx.resources)
                implementation(libs.room.testing)
                implementation(libs.test.compose.uiTest)
            }
        }
    }
}

// Compose UI tests need a rendering backend (Skiko on desktop, device/Robolectric on Android).
// Exclude them from the Android host JVM task to avoid NPE from missing InstrumentationRegistry.
tasks.withType<Test>().configureEach {
    // Separate JVMs per test class, e.g. the two slow backup import tests run side by side
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
    if (name.contains("AndroidHostTest")) {
        filter {
            excludeTestsMatching("*UITest")
            // SavedState is an android.os.Bundle, stubbed on the host JVM; the round-trip runs on desktop
            excludeTestsMatching("*NavSavedStateConfigTest.back stack round-trips*")
        }
    }
}

val isAppStoreRelease: Boolean =
    (project.findProperty("macOsAppStoreRelease") as String?)?.toBoolean() ?: false

// -PmacOsDeveloperId=true: sign the DMG with Developer ID and enable notarizeReleaseDmg (needs the cert in the keychain)
val isDeveloperIdRelease: Boolean =
    (project.findProperty("macOsDeveloperId") as String?)?.toBoolean() ?: false

buildkonfig {
    packageName = "ru.alexeystarchikov.moneywallet"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "APPLICATION_ID", "ru.alexeystarchikov.moneywallet")
        buildConfigField(FieldSpec.Type.STRING, "VERSION_NAME", appFullVersion)
        buildConfigField(FieldSpec.Type.INT, "VERSION_CODE", appVersionCode.toString())

        val fnsClientSecret = project.findProperty("FnsClientSecret") as? String ?: ""
        val yandexClientId = project.findProperty("YANDEX_CLIENT_ID") as? String ?: ""
        val yandexClientSecret = project.findProperty("YANDEX_CLIENT_SECRET") as? String ?: ""
        val msalClientId = project.findProperty("MSAL_CLIENT_ID") as? String ?: ""

        buildConfigField(FieldSpec.Type.STRING, "ShortVersion", appVersion)
        buildConfigField(FieldSpec.Type.STRING, "FullVersion", appFullVersion)
        buildConfigField(FieldSpec.Type.STRING, "FnsClientSecret", fnsClientSecret)
        buildConfigField(FieldSpec.Type.STRING, "AppCopyright", copyrightString)

        buildConfigField(FieldSpec.Type.STRING, "MSAL_CLIENT_ID", msalClientId)
        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_ID", yandexClientId)
        buildConfigField(FieldSpec.Type.STRING, "YANDEX_CLIENT_SECRET", yandexClientSecret)

        val taskName = gradle.startParameter.taskNames.toString()
        val isDebugTask = taskName.isBlank() || !taskName.contains("release", true)
        println("${taskName}isDebugTask=$isDebugTask")
        buildConfigField(FieldSpec.Type.BOOLEAN, "IS_DEBUG_GRADLE_TASK", isDebugTask.toString())
        buildConfigField(FieldSpec.Type.BOOLEAN, "IGNORE_UPDATES", false.toString())
    }

    targetConfigs {
//        this name should be the same as target names you specified
        create("android") {
            val appleServicesId = project.findProperty("APPLE_SERVICES_ID") as? String ?: ""
            val appleRelayUrl = project.findProperty("APPLE_RELAY_URL") as? String ?: ""
            val appleTokenProxyUrl = project.findProperty("APPLE_TOKEN_PROXY_URL") as? String ?: ""

            buildConfigField(FieldSpec.Type.STRING, "APPLE_SERVICES_ID", appleServicesId)
            buildConfigField(FieldSpec.Type.STRING, "APPLE_RELAY_URL", appleRelayUrl)
            buildConfigField(FieldSpec.Type.STRING, "APPLE_TOKEN_PROXY_URL", appleTokenProxyUrl)
        }
        create("desktop") {
            val url = project.findProperty("MEASURE_API_URL") as? String ?: ""
            val key = project.findProperty("MEASURE_DESKTOP_KEY") as? String ?: ""
            buildConfigField(FieldSpec.Type.STRING, "MEASURE_URL", url)
            buildConfigField(FieldSpec.Type.STRING, "MEASURE_KEY", key)

            val appleServicesId = project.findProperty("APPLE_SERVICES_ID") as? String ?: ""
            val appleCallbackPort =
                project.findProperty("APPLE_CALLBACK_PORT") as? String ?: "38472"
            val appleRelayUrl = project.findProperty("APPLE_RELAY_URL") as? String ?: ""
            val appleTokenProxyUrl = project.findProperty("APPLE_TOKEN_PROXY_URL") as? String ?: ""

            buildConfigField(FieldSpec.Type.STRING, "APPLE_SERVICES_ID", appleServicesId)
            buildConfigField(FieldSpec.Type.STRING, "APPLE_RELAY_URL", appleRelayUrl)
            buildConfigField(FieldSpec.Type.INT, "APPLE_CALLBACK_PORT", appleCallbackPort)
            buildConfigField(FieldSpec.Type.STRING, "APPLE_TOKEN_PROXY_URL", appleTokenProxyUrl)

            if (isAppStoreRelease) {
                buildConfigField(FieldSpec.Type.BOOLEAN, "IGNORE_UPDATES", true.toString())
            }
        }
    }
}

kover {
    currentProject {
        sources {
            // Exclude Kover's internal "dev" compilation for the desktop JVM target.
            // Kover reads ALL compilations of a KMP JVM target, including the "dev" variant it
            // creates for instrumentation. BuildKonfig then auto-generates an `actual BuildKonfig`
            // for the resulting `desktopDev` source set — but with no matching `expect` in
            // commonMain, `compileDevKotlinDesktop` fails. Excluding "dev" here removes that
            // task from Kover's dependency graph so koverXmlReportDesktop can succeed.
            excludedSourceSets.add("dev")
        }
    }
}

dependencies {
    // Merge coverage from feature/library modules into composeApp Kover reports.
    kover(project(":currencies"))
    kover(project(":database"))
    kover(project(":loanCalculator"))
    kover(project(":locationkit"))
    kover(project(":map"))
    kover(project(":projection"))
    kover(project(":reports"))
    kover(project(":transactions-kit"))
    kover(project(":uikit"))

    commonMainImplementation(project(":core"))
    commonMainImplementation(project(":database"))
    commonMainImplementation(project(":uikit"))
    commonMainImplementation(project(":locationkit"))
    commonMainImplementation(project(":transactions-kit"))
    commonMainImplementation(project(":preferences"))
    commonMainImplementation(project(":loanCalculator"))
    commonMainImplementation(project(":projection"))
    commonMainImplementation(project(":reports"))
    commonMainImplementation(project(":map"))
    commonMainImplementation(project(":currencies"))
}

compose.desktop {
    application {
        mainClass = "ru.alexeystarchikov.moneywallet.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Pkg)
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
                appCategory = "public.app-category.finance"
                packageBuildVersion = appVersionCode.toString()
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.icns"))
                jvmArgs("-Dapple.awt.application.name=Money Wallet")
                dockName = "Money Wallet"
                minimumSystemVersion = "12.0"
                appStore = isAppStoreRelease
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
                        <string>Application tracks your activity to analyze how you navigate our app and understand budgeting patterns, show you relevant financial product ads, and improve app stability and performance. We collect: navigation data to understand which features you use and when, device resource metrics to identify performance problems, and error reports including the actions that triggered them. Example: if you frequently use expense tracking, we may show you relevant financial service ads, and if we detect stability issues in a specific feature, we'll optimize it.</string>
                        <key>CFBundleShortVersionString</key>
                        <string>$appVersionSemantic</string>
                        <key>CFBundleVersion</key>
                        <string>$appVersionCode</string>
                        <key>NSHumanReadableCopyright</key>
                        <string>$copyrightString</string>
                        <key>ITSAppUsesNonExemptEncryption</key>
                        <false/>
                        """.trimIndent()
                }
                if (isAppStoreRelease) {
                    // Load the native libs signed within the bundle, see bundleMacNativeLibs
                    jvmArgs(
                        "-Djna.boot.library.path=\$APPDIR/resources",
                        "-Dandroidx.sqlite.driver.bundled.path=\$APPDIR/resources",
                    )
                    entitlementsFile.set(project.file("src/desktopMain/resources/entitlements.plist"))
                    runtimeEntitlementsFile.set(project.file("src/desktopMain/resources/runtime-entitlements.plist"))
                    provisioningProfile.set(project.file("src/desktopMain/resources/embedded.provisionprofile"))
                    runtimeProvisioningProfile.set(project.file("src/desktopMain/resources/runtime.provisionprofile"))
                    signing {
                        sign.set(true)
                        identity.set("Aleksei Starchikov")
                    }
                } else if (isDeveloperIdRelease) {
                    // Outside the App Store: Developer ID identity + notarization (#28)
                    signing {
                        sign.set(true)
                        identity.set("Aleksei Starchikov")
                    }
                    notarization {
                        appleID.set(project.findProperty("NOTARIZATION_APPLE_ID") as String? ?: "")
                        password.set(project.findProperty("NOTARIZATION_PASSWORD") as String? ?: "")
                        teamID.set("2PACHQ3LD9")
                    }
                }
            }
            windows {
                iconFile.set(File("${rootDir.toPath()}/composeApp/resources/icon.ico"))
                menu = true
                msiPackageVersion = appVersionSemantic
                exePackageVersion = appVersionSemantic
            }

            buildTypes.release.proguard {
                isEnabled = false
            }
        }
    }
}

/**
 * Puts the JNA and SQLite native libs into the App Store bundle.
 *
 * Why:
 * By default both libs are unpacked from their jars to a temp dir at startup. macOS quarantines
 * files created by a sandboxed app, so Gatekeeper blocks them ("jna….tmp Not Opened").
 */
val bundleMacNativeLibs = tasks.register<Sync>("bundleMacNativeLibs") {
    val isArm = System.getProperty("os.arch") == "aarch64"
    val jnaLib = "com/sun/jna/darwin-${if (isArm) "aarch64" else "x86-64"}/libjnidispatch.jnilib"
    val sqliteLib = "natives/osx_${if (isArm) "arm64" else "x64"}/libsqliteJni.dylib"
    val archives = serviceOf<ArchiveOperations>()
    val nativeJars = configurations.named("desktopRuntimeClasspath").map { classpath ->
        classpath.filter { it.name.matches(Regex("(jna-\\d|sqlite-bundled-jvm-).*\\.jar")) }
    }

    from(nativeJars.map { jars -> jars.map { archives.zipTree(it) } }) {
        include(jnaLib, sqliteLib)
        // jpackage signs only .dylib files; JNA accepts both extensions
        eachFile { path = name.replace(".jnilib", ".dylib") }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("macNativeLibs"))

    doLast {
        val bundled = destinationDir.list().orEmpty().toSet()
        check(bundled == setOf("libjnidispatch.dylib", "libsqliteJni.dylib")) {
            "Unexpected native libs for the App Store bundle: $bundled"
        }
    }
}

if (isAppStoreRelease) {
    tasks.withType<Sync>().matching { it.name == "prepareAppResources" }.configureEach {
        from(bundleMacNativeLibs)
    }
}

/**
 * Removes the `com.apple.quarantine` extended attribute from the built `.app`.
 *
 * Why:
 * Gatekeeper may mark files from the Internet with `com.apple.quarantine`.
 * If any such file ends up inside the `.app`, App Store validation can fail.
 */
val unquarantineApp = tasks.register<Exec>("unquarantineMacApp") {
    group = "macOS"
    description = "Remove com.apple.quarantine from the built .app before signing"
    onlyIf { org.gradle.internal.os.OperatingSystem.current().isMacOsX }

    dependsOn("createReleaseDistributable")

    val appName = "Money Wallet.app" // set to your final .app name
    val appPath = layout.buildDirectory
        .dir("compose/binaries/main-release/app/$appName")
        .map { it.asFile.absolutePath }

    commandLine("xattr", "-dr", "com.apple.quarantine", appPath.get())
}

tasks.matching { it.name == "packageReleasePkg" }.configureEach {
    if (isAppStoreRelease)
        dependsOn(unquarantineApp)
}

// CurrentReleaseNotesTest reads these files. Without this input Gradle treats desktopTest as up to date
// when beta.txt changes but the generated source doesn't, which is the very bug the test looks for
tasks.withType<Test>().matching { it.name == "desktopTest" }.configureEach {
    inputs.dir(rootProject.layout.projectDirectory.dir(STORE_RELEASE_NOTES_PATH))
        .withPropertyName("storeReleaseNotes")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// test.kexe loads MSAL via @rpath/Frameworks, but nothing copies the SPM-built framework there
tasks.matching { it.name == "iosSimulatorArm64Test" }.configureEach {
    doFirst {
        copy {
            from(layout.buildDirectory.dir("spmKmpPlugin/cinterop/scratch/arm64-apple-ios-simulator/release/MSAL.framework"))
            into(layout.buildDirectory.dir("bin/iosSimulatorArm64/debugTest/Frameworks/MSAL.framework"))
        }
    }
}
