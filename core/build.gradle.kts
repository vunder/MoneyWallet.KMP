plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.github.ben-manes.versions")
}

val taskName = gradle.startParameter.taskNames.toString().lowercase()
if (taskName.contains("google") || taskName.contains("rustore")) {
//    apply<com.google.gms.googleservices.GoogleServicesPlugin>()
    apply(plugin = "com.google.gms.google-services")
}
if (taskName.contains("huawei")) {
//    apply<com.huawei.agconnect.agcp.AGCPlugin>()
    apply(plugin = "com.huawei.agconnect")
//    agcp {
//        enableAPMS true
//    }
}

android {
    namespace = "ru.alexeystarchikov.moneywallet.core"
    compileSdk = 34

    defaultConfig {
        minSdk = 23

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }

    flavorDimensions += "store"
    productFlavors {
        create("google") {
            dimension = "store"
        }
        create("huawei") {
            dimension = "store"
        }
        create("amazon") {
            dimension = "store"
        }
        create("rustore") {
            dimension = "store"
        }
    }
    sourceSets {
        getByName("google").java.srcDirs("src/google/java")
        getByName("huawei").java.srcDirs("src/huawei/java")
        getByName("amazon").java.srcDirs("src/amazon/java")
        getByName("rustore").java.srcDirs("src/rustore/java")
    }
}

val googleImplementation by configurations
val huaweiImplementation by configurations
val amazonImplementation by configurations
val rustoreImplementation by configurations

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("com.google.android.material:material:1.9.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")

    //AppCenter
    implementation("com.microsoft.appcenter:appcenter-analytics:5.0.2")
    implementation("com.microsoft.appcenter:appcenter-crashes:5.0.2")
    //GoogleAnalytics
    implementation("com.google.firebase:firebase-analytics-ktx:21.3.0")

    //Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
    implementation("com.squareup.okhttp3:okhttp:5.0.0-alpha.2")
    implementation("com.squareup.okhttp3:okhttp-urlconnection:5.0.0-alpha.2")
//    implementation("ru.gildor.coroutines:kotlin-coroutines-okhttp:1.0")

    //HMS
    //https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/hmssdk-kit-0000001050042513
    // to prompt to download HMS Core (https://developer.huawei.com/consumer/en/doc/development/hmscore-common-Guides/integrate-sdk-installer-0000001271165922)
    huaweiImplementation("com.huawei.hms:hmscoreinstaller:6.12.0.300")
    huaweiImplementation("com.huawei.hms:hianalytics:6.12.0.300")
    //https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-crash-sdkchangenotes-0000001054941952
    huaweiImplementation("com.huawei.agconnect:agconnect-crash:1.9.1.301")
    //https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-apm-android-releasenotes-0000001052887266#EN-US_TOPIC_0000001052887266__p125803811191
    huaweiImplementation("com.huawei.agconnect:agconnect-apms:1.6.2.300")
    //Google
    googleImplementation("com.google.android.gms:play-services-base:18.2.0")
    //Amazon
    //RuStore
}
