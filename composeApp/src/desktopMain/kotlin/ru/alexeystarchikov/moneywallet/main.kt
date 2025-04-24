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

fun main() {
    initKoin()
    runBlocking {
        val koin = KoinPlatform.getKoin()
        val language = koin.get<ApplicationPreferenceAccessor>().languageFlow.first()
        if (language != "System" && language != "Default" && language.contains('-')) {
            val parts = language.split('-')
            java.util.Locale.setDefault(java.util.Locale(parts[0], parts[1]))
        }
    }
    System.setProperty("apple.awt.application.name", "Money Wallet")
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