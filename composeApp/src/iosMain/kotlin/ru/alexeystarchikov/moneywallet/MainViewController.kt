package ru.alexeystarchikov.moneywallet

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.GlobalBus
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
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

    localSubscriptionHelper = object : SubscriptionHelper {
        override fun setShowProgressHandler(handler: ((String) -> Unit)?) {
//            TODO("Not yet implemented")
        }

        override fun setHideProgressHandler(handler: (() -> Unit)?) {
//            TODO("Not yet implemented")
        }

        override fun setErrorHandler(handler: (() -> Unit)?) {
//            TODO("Not yet implemented")
        }

        override fun launchBilling(onError: (String) -> Unit) {
            GlobalBus.post(ShowSnackbarMessageEvent("Billing is not available yet on desktop"))
        }
    }

    App()
}

lateinit var mapViewController: () -> UIViewController