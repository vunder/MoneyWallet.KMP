package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialog
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppAnalyticsDialog

/** Asks for the analytics consent once; call before the navigation, so that What's new waits for it. */
@Composable
fun AppAnalyticsDialogWrapper(startupDialogs: StartupDialogs) {
    val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
    LaunchedEffect(Unit) {
        startupDialogs.check(
            StartupDialog.AnalyticsConsent,
            analyticsPreferenceAccessor.everAskedForTracking.take(1).map { !it }
        )
    }
    val state by startupDialogs.state.collectAsState()
    if (!state.isVisible(StartupDialog.AnalyticsConsent))
        return

    val onClose = { startupDialogs.setOpen(StartupDialog.AnalyticsConsent, false) }
    val appTracerConfigurator = koinInject<AppTracerConfigurator>()

    AppAnalyticsDialog(
        onAgree = {
            onClose()
            CoroutineScope(Dispatchers.IO).launch {
                analyticsPreferenceAccessor.setEverAskedForTracking(true)
                analyticsPreferenceAccessor.setSendAnalytics(true)
                analyticsPreferenceAccessor.setCrashReports(true)
                appTracerConfigurator.init(analyticReports = true, crashReports = true)
            }
        },
        onDisagree = {
            onClose()
            CoroutineScope(Dispatchers.IO).launch {
                analyticsPreferenceAccessor.setEverAskedForTracking(true)
                analyticsPreferenceAccessor.setSendAnalytics(false)
                analyticsPreferenceAccessor.setCrashReports(false)
                appTracerConfigurator.stop()
            }
        }
    )
}
