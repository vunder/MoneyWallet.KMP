plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "ru.alexeystarchikov.moneywallet.map_huawei"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()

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
        sourceCompatibility = JavaVersion.VERSION_18
        targetCompatibility = JavaVersion.VERSION_18
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.android.material)

    implementation(libs.hms.maps)
    implementation(libs.hms.maps.basic)
    constraints {
        // ponytail: maps 6.15.1.324 wants security-* 2.1.0.300, which is missing from Huawei's repo; drop once published
        implementation("com.huawei.android.hms:security-base") { version { strictly("2.0.0.302") } }
        implementation("com.huawei.android.hms:security-intent") { version { strictly("2.0.0.302") } }
    }

    implementation(libs.compose.material3)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.activity.compose)
    // Android Studio Preview support
    implementation(libs.androidx.compose.ui.tooling.preview)

    implementation(project(":core"))
    implementation(project(":uikit"))
    api(project(":locationkit"))
    api(project(":map"))
}
