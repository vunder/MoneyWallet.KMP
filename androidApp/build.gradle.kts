plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.googlePublish)
    alias(libs.plugins.huaweiPublish)
    alias(libs.plugins.rustorePublish)
    alias(libs.plugins.sh.measure.android.gradle)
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

val appVersionCode = getVersionCode()
val appVersion = getVersionTag()
val appFullVersion = getFullVersion()

android {
    namespace = "ru.alexeystarchikov.moneywallet"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "ru.alexeystarchikov.moneywallet"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appFullVersion

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        compose = true
        resValues = true
    }
    signingConfigs {
        create("release") {
            storeFile = file(project.property("RELEASE_STORE_FILE") as String)
            storePassword = project.property("RELEASE_STORE_PASSWORD") as String
            keyAlias = project.property("RELEASE_KEY_ALIAS") as String
            keyPassword = project.property("RELEASE_KEY_PASSWORD") as String

            enableV2Signing = true
        }
    }

    flavorDimensions += "store"
    productFlavors {
        create("google") {
            isDefault = true
            dimension = "store"
            val googleMapsApiKey = project.property("GOOGLE_MAPS_API_KEY") as String
            val measureApiKey = (project.property("MEASURE_GOOGLE_API_KEY") as String).trim()
            buildConfigField("String", "MapsApiKey", "\"$googleMapsApiKey\"")
            resValue("string", "maps_api_key", googleMapsApiKey)
            manifestPlaceholders["measureApiKey"] = measureApiKey
        }
        create("huawei") {
            dimension = "store"
            val measureApiKey = (project.property("MEASURE_HUAWEI_API_KEY") as String).trim()
            manifestPlaceholders["measureApiKey"] = measureApiKey
            proguardFiles("proguard-rules-huawei.pro")
        }
        create("rustore") {
            dimension = "store"
            val googleMapsApiKey = project.property("GOOGLE_MAPS_API_KEY") as String
            val consoleApplicationId =
                project.property("RU_STORE_CONSOLE_APPLICATION_ID") as String
            val measureApiKey = (project.property("MEASURE_RUSTORE_API_KEY") as String).trim()
            buildConfigField("String", "MapsApiKey", "\"$googleMapsApiKey\"")
            resValue("string", "maps_api_key", googleMapsApiKey)
            resValue("string", "CONSOLE_APPLICATION_ID", consoleApplicationId)
            manifestPlaceholders["measureApiKey"] = measureApiKey
        }
    }

    sourceSets {
        getByName("google") {
            kotlin.directories.add("src/android-google/kotlin")
            manifest.srcFile("src/android-google/AndroidManifest.xml")
        }
        getByName("huawei") {
            kotlin.directories.add("src/android-huawei/kotlin")
            res.directories.add("src/android-huawei/res")
            manifest.srcFile("src/android-huawei/AndroidManifest.xml")
        }
        getByName("rustore") {
            kotlin.directories.add("src/android-rustore/kotlin")
            manifest.srcFile("src/android-rustore/AndroidManifest.xml")
        }
    }
    buildTypes {
        all {
            val measureApiUrl = (project.property("MEASURE_API_URL") as String).trim()

            buildConfigField("String", "ShortVersion", "\"$appVersion\"")
            resValue("string", "full_version", appFullVersion)
            resValue("string", "short_version", appVersion)
            resValue("string", "app_copyright", copyrightString)
            manifestPlaceholders["measureApiUrl"] = measureApiUrl

            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        getByName("debug") {
            isDebuggable = true
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isCrunchPngs = true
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
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        disable.add("NullSafeMutableLiveData")
    }
}

val googleImplementation = configurations.getByName("googleImplementation")
val huaweiImplementation = configurations.getByName("huaweiImplementation")
val rustoreImplementation = configurations.getByName("rustoreImplementation")

// Measure symbolicates release crashes only if its plugin can read the API key from the merged
// manifest; otherwise it just logs an error and skips uploading the R8 mapping.
tasks.withType<sh.measure.ExtractManifestDataTask>().configureEach {
    if (!name.endsWith("ReleaseManifestData")) return@configureEach
    val manifestData = manifestOutputProperty
    doFirst { manifestData.get().asFile.delete() }
    doLast {
        check(manifestData.get().asFile.exists()) {
            "Measure API key/URL is missing or invalid in the merged manifest"
        }
    }
}

// Check before R8 so a bad key stops the build before anything is packaged or published
tasks.configureEach {
    Regex("minify(.+Release)WithR8").matchEntire(name)?.let {
        dependsOn("extract${it.groupValues[1]}ManifestData")
    }
}

// Debug builds have no R8 mapping to upload
tasks.withType<sh.measure.BuildUploadTask>().configureEach {
    if (name.endsWith("DebugBuildToMeasure")) enabled = false
}

dependencies {
    implementation(projects.core)
    implementation(projects.preferences)
    implementation(projects.uikit)
    implementation(projects.database)
    implementation(projects.reports)
    implementation(projects.composeApp)

    implementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)

    implementation(libs.android.material)
    implementation(libs.androidx.appcompat)
    implementation(libs.core.ktx)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    implementation(libs.navigation3.runtime)

    implementation(libs.startup.runtime)

    // Koin (IoC)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
//    implementation(libs.koin.core.coroutines)
//    implementation(libs.koin.compose.viewmodel.navigation)
//    implementation(libs.koin.navigation)
//    implementation(libs.koin.workmanager)

    // For ui tests
    implementation(libs.test.mokkery.gradle)
    debugImplementation(libs.compose.ui.tooling)

    //Google
    googleImplementation(libs.billingclient.billing.ktx)
    googleImplementation(libs.play.services.code.scanner)
    googleImplementation(libs.play.app.update.ktx)
    googleImplementation(libs.play.review.ktx)
    googleImplementation(project(":locationkit-google"))
    googleImplementation(project(":map-google"))
    //RuStore
//    rustoreImplementation(libs.rustore.billingclient)
    rustoreImplementation(libs.rustore.review)
    rustoreImplementation(libs.play.services.code.scanner)
    rustoreImplementation(libs.rustore.appupdate)
    rustoreImplementation(project(":locationkit-rustore"))
    rustoreImplementation(project(":map-google"))
    //HMS
    //https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/hmssdk-kit-0000001050042513
    huaweiImplementation(libs.hms.iap)
    // Check for app Updates (https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/appgallerykit-change-history-0000001055681410)
    huaweiImplementation(libs.hms.appservice)
    huaweiImplementation(libs.hms.scanplus)
    huaweiImplementation(project(":locationkit-huawei"))
    huaweiImplementation(project(":locationkit-huawei"))
    huaweiImplementation(project(":map-huawei"))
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

rustorePublish {
    instances {
        create("rustoreRelease") {
            credentialsPath = file("rustore-publish-key.json").path
            buildFormat = ru.cian.rustore.publish.BuildFormat.APK
            // No draft-only mode: goes to moderation, then waits for a manual publish
            publishType = ru.cian.rustore.publish.PublishType.MANUAL
            minAndroidVersion = "8"
            developerContacts = ru.cian.rustore.publish.DeveloperContacts(
                email = "support@money-wallet.net",
                website = "https://money-wallet.net",
                vkCommunity = "https://vk.ru/moneywallet",
            )
            releaseNotes = listOf(
                ru.cian.rustore.publish.ReleaseNote(
                    lang = "ru-RU",
                    filePath = file("src/google/play/release-notes/ru-RU/beta.txt").path
                )
            )
        }
    }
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
                    "dir" to "${project.projectDir.toPath()}/src/google/play/release-notes",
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
