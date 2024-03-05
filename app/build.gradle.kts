plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.serialization")
    kotlin("plugin.parcelize")
    id("dagger.hilt.android.plugin")
    id("com.google.devtools.ksp")

    id("com.github.ben-manes.versions")
    id("com.github.triplet.play")
    id("ru.cian.huawei-publish-gradle-plugin")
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

fun getVersionCode(): Int {
    return try {
//        val branchName = "git rev-parse --abbrev-ref HEAD".execute().text.trim()
//        println "branchName: " + branchName
//        println "git rev-list " + branchName + " --count"
//        val process = ("git rev-list " + branchName + " --count").runCommand()
        val codeText = "git rev-list master --count".runCommand()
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

fun getVersionTag(): String {
    return try {
        val tagText = "git describe --tags --abbrev=0".runCommand()
        println("tag: $tagText")
        "\"" + tagText + "\""
    } catch (ex: Exception) {
        println(ex)
        "1.0"
    }
}

android {
    namespace = "ru.alexeystarchikov.moneywallet"
    compileSdk = 34
    buildToolsVersion = "33.0.2"
    defaultConfig {
        applicationId = "ru.alexeystarchikov.moneywallet"
        minSdk = 23
        targetSdk = 34
        multiDexEnabled = true
        versionCode = getVersionCode()
        versionName = getFullVersion()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
//        testInstrumentationRunnerArguments += mapOf("runnerBuilder" to "de.mannodermaus.junit5.AndroidJUnit5Builder")
        vectorDrawables.useSupportLibrary = true
        resourceConfigurations += listOf("en", "ru", "cs")
        addManifestPlaceholders(
            mapOf(
                "YANDEX_CLIENT_ID" to "4abd8c6ecda64839a6b98469effa898b"
            )
        )
        multiDexEnabled = true // for Calendar lib (when minSdkVersion<26)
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
    flavorDimensions += "store"
    productFlavors {
        val googleMapsApiKey = project.properties["GOOGLE_MAPS_API_KEY"] as String

        create("google") {
            val azureHubName = project.properties["AzureHubName"] as String
            val azureHubConnectionString = project.properties["AzureHubConnectionString"] as String

            isDefault = true
            dimension = "store"
            buildConfigField("String", "MapsApiKey", googleMapsApiKey)
            buildConfigField("String", "AzureHubName", azureHubName)
            buildConfigField("String", "AzureHubConnectionString", azureHubConnectionString)
            resValue("string", "maps_api_key", googleMapsApiKey)
        }
        create("huawei") {
            dimension = "store"
        }
        create("amazon") {
            dimension = "store"
            buildConfigField("String", "MapsApiKey", googleMapsApiKey)
            resValue("string", "maps_api_key", googleMapsApiKey)
        }
        create("rustore") {
            dimension = "store"
            buildConfigField("String", "MapsApiKey", googleMapsApiKey)
            resValue("string", "maps_api_key", googleMapsApiKey)
//            buildConfigField "String", "MapsApiKey", RU_STORE_MAPS_TOKEN
//            resValue "string", "maps_api_key", RU_STORE_MAPS_TOKEN
        }
    }
    buildTypes {
        all {
            val appCenterSecret = project.properties["APP_CENTER_SECRET"] as String
            val fnsClientSecret = project.properties["FnsClientSecret"] as String

            buildConfigField("String", "ShortVersion", getVersionTag())
            buildConfigField("String", "AppCenterSecret", appCenterSecret)
            buildConfigField("String", "FnsClientSecret", fnsClientSecret)
            resValue("string", "full_version", getFullVersion())
            resValue("string", "short_version", getVersionTag())
            resValue("string", "app_copyright", "Copyright © 2018-2024")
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
    }
    buildFeatures {
        dataBinding = true
        //https://developer.android.com/topic/libraries/view-binding?utm_medium=studio-assistant-stable&utm_source=android-studio-3-6
        viewBinding = true
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
    // Configuring release uploads
    playConfigs {
        create("google") {
            enabled.set(true)
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        // Enable support for the new language APIs - for Calendar lib (when minSdkVersion<26)
        sourceCompatibility = JavaVersion.VERSION_18
        targetCompatibility = JavaVersion.VERSION_18
    }
    kotlinOptions {
        jvmTarget = JavaVersion.VERSION_18.toString()
//        useIR = true
    }
    sourceSets {
//        main.java.srcDirs += "src/main/kotlin"
//        test.java.srcDirs += "src/test/kotlin"
        getByName("androidTest").assets.srcDirs("$projectDir/schemas")
        getByName("google").java.srcDirs("src/google/java")
        getByName("huawei").java.srcDirs("src/huawei/java")
        getByName("amazon").java.srcDirs("src/amazon/java")
        getByName("rustore").java.srcDirs("src/rustore/java")
        if (taskName.contains("amazon")) {
            getByName("main").jniLibs.srcDirs("libs-amazon")
        }
    }
    packaging {
        jniLibs {
            excludes += listOf("repackage/**", "META-INF/maven/**", "META-INF/maven/**")
        }
        resources {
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
    // Excel libs from https://github.com/andruhon/android5xlsx
    androidResources {
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~"
        noCompress += "db"
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    tasks.withType<Test> {
        useJUnitPlatform()
        reports {
            junitXml.required.set(true)
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

play {
    enabled.set(false)
    track.set("beta")//("production")
    defaultToAppBundles.set(true)
    releaseStatus.set(com.github.triplet.gradle.androidpublisher.ReleaseStatus.COMPLETED)
    serviceAccountCredentials.set(file("google-play-builds-upload-key.json"))
    releaseName.set("${getVersionCode()} (" + getFullVersion() + ")")
}

huaweiPublish {
    instances {
        create("huaweiRelease") {
            credentialsPath = "$rootDir\\app\\huawei-appgallery-builds-upload-key.json"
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
                    "dir" to "$projectDir/src/google/play/release-notes",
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

ksp {
    // ROOM arguments for migrations
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

val kotlin_version: String by project
val hilt_version: String by project
val junit_version: String by project
val room_version: String by project
val coroutines_version: String by project
val serialization_version: String by project
val lifecycle_version: String by project

val googleImplementation by configurations
val huaweiImplementation by configurations
val amazonImplementation by configurations
val rustoreImplementation by configurations

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.3")// for Calendar lib (when minSdkVersion<26)
    implementation(fileTree(mapOf("include" to "*.jar", "dir" to "libs")))
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1") {
        exclude(group = "com.android.support", module = "support-annotations")
    }

    //Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:$kotlin_version")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutines_version")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:$coroutines_version")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:$serialization_version")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:$serialization_version")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:$serialization_version")

    //AndroidX
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.vectordrawable:vectordrawable:1.1.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.constraintlayout:constraintlayout-solver:2.0.4")
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    //Lifecycle
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-common-java8:$lifecycle_version")

    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.recyclerview:recyclerview-selection:1.1.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0-beta02")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    implementation("androidx.paging:paging-runtime-ktx:3.2.1")
    implementation("androidx.paging:paging-compose:3.3.0-alpha02")
    implementation("androidx.startup:startup-runtime:1.1.1")
//    implementation("androidx.window:window:1.2.0-beta04")

    //Room
    implementation("androidx.room:room-runtime:$room_version")
    ksp("androidx.room:room-compiler:$room_version")
    androidTestImplementation("androidx.room:room-testing:$room_version")
    implementation("androidx.room:room-ktx:$room_version")

    // Hilt (IoC)
    implementation("com.google.dagger:hilt-android:$hilt_version")
    ksp("com.google.dagger:hilt-android-compiler:$hilt_version")
    implementation("androidx.hilt:hilt-work:1.1.0") // for WorkManager injection
    ksp("androidx.hilt:hilt-compiler:1.1.0") // for WorkManager injection
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0") // for compose navigation
    // Hilt For instrumentation tests
    androidTestImplementation("com.google.dagger:hilt-android-testing:$hilt_version")
    kspAndroidTest("com.google.dagger:hilt-compiler:$hilt_version")
    // Hilt For local unit tests
    testImplementation("com.google.dagger:hilt-android-testing:$hilt_version")
    kspAndroidTest("com.google.dagger:hilt-compiler:$hilt_version")

    // Unit tests
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("androidx.test:runner:1.5.2")
    testImplementation("org.junit.jupiter:junit-jupiter-api:$junit_version")
    androidTestImplementation("org.junit.jupiter:junit-jupiter-api:$junit_version")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:$junit_version")
    testImplementation("org.junit.jupiter:junit-jupiter-params:$junit_version")
    androidTestImplementation("org.junit.jupiter:junit-jupiter-params:$junit_version")
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine:$junit_version")
    testImplementation("org.junit.platform:junit-platform-launcher:1.10.1")
    testImplementation("org.powermock:powermock-module-junit4:2.0.9")
    testImplementation("org.powermock:powermock-api-mockito2:2.0.9")
//    testImplementation("org.mockito:mockito-inline:4.11.0")
//    testImplementation("org.mockito.kotlin:mockito-kotlin:4.1.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:$coroutines_version")

    //Material
    implementation("com.google.android.material:material:1.10.0")

    //Compose
    val composeBom = platform("androidx.compose:compose-bom:2024.01.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.constraintlayout:constraintlayout-compose:1.0.1")
    //To combine View and Compose
    implementation("androidx.compose.ui:ui")
//    implementation("androidx.compose.ui:ui-viewbinding")
//    implementation("androidx.compose.ui:ui-graphics:$compose_version")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.7.6")
    implementation("androidx.compose.material3:material3-window-size-class:1.1.2")
    // Android Studio Preview support
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // UI Tests
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    // Optional - Integration with activities
    implementation("androidx.activity:activity-compose:1.8.2")
    // Optional - Integration with ViewModels
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycle_version")
    // Tracing
//    debugImplementation("androidx.compose.runtime:runtime-tracing:1.0.0-alpha04")

    //Glance
    implementation("androidx.glance:glance-appwidget:1.0.0")
    implementation("androidx.glance:glance-material3:1.0.0")

    //HMS
    //https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/hmssdk-kit-0000001050042513
    // to prompt to download HMS Core (https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/integrate-sdk-installer-0000001271165922)
    huaweiImplementation("com.huawei.hms:hmscoreinstaller:6.12.0.300")
    huaweiImplementation("com.huawei.hms:location:6.11.0.301")
    huaweiImplementation("com.huawei.hms:maps:6.11.2.301")
    huaweiImplementation("com.huawei.hms:iap:6.13.0.300")
    // Check for app Updates (https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/appgallerykit-change-history-0000001055681410)
    huaweiImplementation("com.huawei.hms:appservice:6.10.0.301")
    huaweiImplementation("com.huawei.hms:push:6.12.0.300")
    huaweiImplementation("com.huawei.hms:hianalytics:6.12.0.300")
    huaweiImplementation("com.huawei.hms:scanplus:2.12.0.301")
    //https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-crash-sdkchangenotes-0000001054941952
    huaweiImplementation("com.huawei.agconnect:agconnect-crash:1.9.1.301")
    //https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-apm-android-releasenotes-0000001052887266
    huaweiImplementation("com.huawei.agconnect:agconnect-apms:1.6.2.300")
    //Google
    googleImplementation("com.google.android.gms:play-services-base:18.3.0")
    googleImplementation("com.google.android.gms:play-services-maps:18.2.0")
    googleImplementation("com.google.maps.android:android-maps-utils:3.8.2")
    googleImplementation("com.google.android.gms:play-services-basement:18.3.0")
    googleImplementation("com.google.android.gms:play-services-location:21.1.0")
    googleImplementation("com.android.billingclient:billing-ktx:6.1.0")
    googleImplementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    googleImplementation("com.google.android.play:app-update:2.1.0")
    googleImplementation("com.google.android.play:app-update-ktx:2.1.0")
    googleImplementation("com.google.android.play:review:2.0.1")
    googleImplementation("com.google.android.play:review-ktx:2.0.1")
    googleImplementation("com.microsoft.azure:notification-hubs-android-sdk-fcm:1.1.6")
    //Amazon
    amazonImplementation("com.google.android.gms:play-services-maps:18.2.0")
    amazonImplementation("com.google.maps.android:android-maps-utils:3.8.2")
    amazonImplementation("com.amazon.device:amazon-appstore-sdk:3.0.4")
    //RuStore
    rustoreImplementation("ru.rustore.sdk:billingclient:5.0.0")
    rustoreImplementation("ru.rustore.sdk:pushclient:1.3.0")
    rustoreImplementation("ru.rustore.sdk:review:2.0.0")
    rustoreImplementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    rustoreImplementation("com.google.android.gms:play-services-maps:18.2.0")
    rustoreImplementation("com.google.maps.android:android-maps-utils:3.8.2")
    rustoreImplementation("com.google.android.gms:play-services-location:21.1.0")
//    rustoreImplementation("ru.rustore.geo:mapkit:1.0.301")
    rustoreImplementation("ru.rustore.sdk:appupdate:2.0.0")

    // MS Auth
    implementation("com.microsoft.identity.client:msal:5.0.1")
    // Yandex Auth
    implementation("com.yandex.android:authsdk:2.5.1")

    //Third-party
    implementation("com.brandongogetap:stickyheaders:0.6.2")
    implementation("com.github.PhilJay:MPAndroidChart:3.1.0")
    implementation("com.jaredrummler:colorpicker:1.1.0")
    implementation("com.github.doyaaaaaken:kotlin-csv-jvm:1.9.3")
    implementation("com.kizitonwose.calendar:compose:2.4.1")
    implementation("com.github.yeocak:ComposableTimelineView:0.6")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.7")
    // FlowBus
    implementation("com.github.Kosert.FlowBus:FlowBus:1.1")
    implementation("com.github.Kosert.FlowBus:FlowBus-android:1.1")
    // Compose helpers
    implementation("com.maxkeppeler.sheets-compose-dialogs:core:1.2.1")
    implementation("com.maxkeppeler.sheets-compose-dialogs:calendar:1.2.1")
    // Compose reorder
    implementation("org.burnoutcrew.composereorderable:reorderable:0.9.6")

    implementation("com.github.vunder:dotmimsync:1.0.5")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
    implementation("com.squareup.okhttp3:okhttp:5.0.0-alpha.2")
//    implementation("com.squareup.okhttp3:logging-interceptor:5.0.0-alpha.2")
    implementation("com.squareup.okhttp3:okhttp-urlconnection:5.0.0-alpha.2")
    implementation("ru.gildor.coroutines:kotlin-coroutines-okhttp:1.0")

    //AppCenter
    implementation("com.microsoft.appcenter:appcenter-analytics:5.0.4")
    implementation("com.microsoft.appcenter:appcenter-crashes:5.0.4")
    //GoogleAnalytics
    implementation(platform("com.google.firebase:firebase-bom:32.4.0"))
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

//    debugimplementation("com.squareup.leakcanary:leakcanary-android:2.5")
}

//configurations.all {
//    resolutionStrategy {
//        failOnChangingVersions()
//        force "androidx.core:core-ktx:1.12.0"
//    }
//}
