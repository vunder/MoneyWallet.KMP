package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Money Wallet",
        ) {
            App()
        }
    }
}