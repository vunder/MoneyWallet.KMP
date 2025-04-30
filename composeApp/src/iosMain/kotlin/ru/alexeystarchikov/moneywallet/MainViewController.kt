package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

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

    val coroutineScope = CoroutineScope(Dispatchers.IO)
    val syncPreferenceAccessor = koinInject<SynchronizationPreferenceAccessor>()
    val authWrapper = koinInject<AuthLayerWrapper>(named("GenericSync"))
    coroutineScope.launch {
        if (syncPreferenceAccessor.syncEnabledFlow.first()) {
            authWrapper.initialize(false)
        }
    }

    App()
}

lateinit var mapViewController: () -> UIViewController