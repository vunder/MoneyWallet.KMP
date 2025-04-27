package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.compose.koinInject
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor

fun MainViewController(
    mapUIViewController: () -> UIViewController
) = ComposeUIViewController(
    configure = {
        initKoin()
    }
) {
    mapViewController = mapUIViewController
    val appPrefs = koinInject<ApplicationPreferenceAccessor>()
    runBlocking {
        val language = appPrefs.languageFlow.first()
        NSUserDefaults.standardUserDefaults.setObject(arrayListOf(language), "AppleLanguages")
    }
    App()
}

lateinit var mapViewController: () -> UIViewController