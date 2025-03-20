package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import ru.alexeystarchikov.moneywallet.di.initKoin

fun main() {
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Money Wallet",
        ) {
            App()
        }
    }
}