plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.android.built.in1.kotlin)
}

android {
    namespace = "ru.alexeystarchikov.moneywallet.locationkit_google"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt())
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
}

dependencies {
    implementation(libs.core.ktx)

    implementation(libs.play.services.location)

    implementation(libs.koin.core)

    implementation(project(":core"))
    api(project(":locationkit"))
}
