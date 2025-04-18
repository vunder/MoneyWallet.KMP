package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.alexeystarchikov.moneywallet.di.initKoin

fun MainViewController(
    mapUIViewController: () -> UIViewController
) = ComposeUIViewController(
    configure = {
        initKoin()
    }
) {
    mapViewController = mapUIViewController
    App()
}

lateinit var mapViewController: () -> UIViewController