package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppAnalyticsDialog

@Composable
fun AppAnalyticsDialogWrapper(onClose: () -> Unit) {
    val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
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
