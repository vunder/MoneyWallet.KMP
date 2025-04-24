package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Theme

fun main() {
    initKoin()
    val theme: Theme
    val useDynamicColors: Boolean
    runBlocking {
        val koin = KoinPlatform.getKoin()
        val appPrefs = koin.get<ApplicationPreferenceAccessor>()
        val language = appPrefs.languageFlow.first()
        if (language != "System" && language != "Default" && language.contains('-')) {
            val parts = language.split('-')
            java.util.Locale.setDefault(java.util.Locale(parts[0], parts[1]))
        }

        theme = appPrefs.themeFlow.first()
//        useDynamicColors = appPrefs.useDynamicColorFlow.first()
    }

    System.setProperty("apple.awt.application.name", "Money Wallet")
//    System.setProperty(
//        "apple.awt.application.appearance",
//        when (theme) {
//            Theme.System -> "system"
//            Theme.Dark -> "dark"
//            Theme.Light -> "light"
//        }
//    )

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Money Wallet",
            icon = painterResource(Res.drawable.ic_icon)
        ) {
            App()
        }
    }
}