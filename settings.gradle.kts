pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven(url = "https://developer.huawei.com/repo/")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()

        maven(url = "https://jcenter.bintray.com")
        maven(url = "https://jitpack.io")
        maven(url = "https://developer.huawei.com/repo/")
        maven(url = "https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1")
//        maven(url = "https://dl.bintray.com/microsoftazuremobile/SDK")
        maven(url = "https://artifactory-external.vkpartner.ru/artifactory/maven")
//        maven(
//            url = uri("https://maven.pkg.github.com/GEORS/MAPS-SDK-ANDROID"),
//            credentials = credentials(
//                username = "vunder@bk.ru",
//                password = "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"
//            )
//        )
    }
}

rootProject.name = "MoneyWallet.Android"
include(":app")
