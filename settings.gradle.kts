rootProject.name = "MoneyWallet"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        mavenCentral()
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        gradlePluginPortal()
        maven { url = uri("https://developer.huawei.com/repo/") }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        maven { url = uri("https://jcenter.bintray.com") }
        maven { url = uri("https://jitpack.io") }
        maven { url = uri("https://developer.huawei.com/repo/") }
        maven { url = uri("https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1") }
        maven { url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed") }
        maven {
            url = uri("https://maven.pkg.github.com/crossoid/Kotlin-Native-BigDecimal/")
            credentials {
                val localProperties = File(rootDir, "local.properties").let { file ->
                    if (file.exists()) {
                        file.inputStream().use {
                            java.util.Properties().apply { load(it) }
                        }
                    } else {
                        java.util.Properties().apply {
                            this.setProperty("github_user", "")
                            this.setProperty("github_token", "")
                        }
                    }
                }
                val ghUsername: String
                val ghPassword: String
                try {
                    ghUsername = localProperties.getValue("github_user") as String
                    ghPassword = localProperties.getValue("github_token") as String
                } catch (_: NoSuchElementException) {
                    throw RuntimeException("ERROR: 'github_user' or 'github_token' not defined in local.properties, please consult https://github.com/Crossoid/Kotlin-Native-BigDecimal/blob/master/README.md")
                }

                username = ghUsername
                password = ghPassword
            }
        }
        mavenLocal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":core")
include(":database")
include(":composeApp")
include(":uikit")
include(":preferences")
include(":loanCalculator")
include(":transactions-kit")
include(":projection")
include(":map")
include(":locationkit")
include(":map-google")
include(":map-huawei")
include(":locationkit-google")
include(":locationkit-rustore")
include(":locationkit-huawei")
include(":currencies")
include(":reports")
include(":androidApp")
