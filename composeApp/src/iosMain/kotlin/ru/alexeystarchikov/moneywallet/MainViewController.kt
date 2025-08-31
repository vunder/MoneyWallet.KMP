package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.LaunchedEffect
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
import platform.AppTrackingTransparency.ATTrackingManager
import platform.Foundation.NSUserDefaults
import ru.alexeystarchikov.moneywallet.application.requestAppTracking
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin()
    }
) {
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

    val appTracerConfigurator = koinInject<AppTracerConfigurator>()
    val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
    LaunchedEffect(Unit) {
        val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
        val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
        when (ATTrackingManager.trackingAuthorizationStatus) {
            platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusNotDetermined ->
                CoroutineScope(Dispatchers.Main).launch {
                    requestAppTracking {
                        if (it) {
                            appTracerConfigurator.init(analyticReports, crashReports)
                        }
                    }
                }

            platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized ->
                appTracerConfigurator.init(analyticReports, crashReports)
        }
    }

    App()
}