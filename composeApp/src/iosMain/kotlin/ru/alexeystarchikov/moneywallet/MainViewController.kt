package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.GlobalBus
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import platform.AppTrackingTransparency.ATTrackingManager
import platform.Foundation.NSException
import platform.Foundation.NSSetUncaughtExceptionHandler
import platform.Foundation.NSUncaughtExceptionHandler
import platform.Foundation.NSUserDefaults
import ru.alexeystarchikov.moneywallet.application.AppTracker
import ru.alexeystarchikov.moneywallet.application.requestAppTracking
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.database.application.ensureInterruptedRestoreRecovered
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import kotlin.experimental.ExperimentalNativeApi
import kotlin.time.Duration.Companion.seconds

@OptIn(DelicateCoroutinesApi::class, ExperimentalNativeApi::class, ExperimentalForeignApi::class)
fun MainViewController() = ComposeUIViewController(
    configure = {
        ensureInterruptedRestoreRecovered()
        initKoin()
    }
) {
    setUnhandledExceptionHook { exception ->
        AppTracker.trackErrorWithMeasure(
            exception,
            mapOf("Source" to "setUnhandledExceptionHook"),
            "setUnhandledExceptionHook"
        )
        GlobalBus.post(
            ShowSnackbarMessageEvent(
                message = "Unhandled exception - ${exception.message}",
                canDismiss = true
            )
        )
//        terminateWithUnhandledException(exception)
    }
    val handler: CPointer<NSUncaughtExceptionHandler> = staticCFunction { nsException ->
        nsException?.let {
            nsUncaughtExceptionHandler(it, mapOf("Source" to "NSSetUncaughtExceptionHandler"))
        }
    }
    NSSetUncaughtExceptionHandler(handler)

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
        override fun isAvailable(): Boolean = false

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
            GlobalBus.post(ShowSnackbarMessageEvent("Billing is not available yet on iOS"))
        }
    }

    val appTracerConfigurator = koinInject<AppTracerConfigurator>()
    val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
    LaunchedEffect(Unit) {
        val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
        val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
        val channel = Channel<Boolean>()
        Log.d("", "request iteration")
        while (!channel.isClosedForReceive) {
            when (ATTrackingManager.trackingAuthorizationStatus) {
                platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusNotDetermined -> {
                    Log.d("", "tracking not determined, making request")
                    CoroutineScope(Dispatchers.Main).launch {
                        requestAppTracking {
                            Log.d("", "tracking request result $it")
                            if (it == true) {
                                appTracerConfigurator.init(analyticReports, crashReports)
                            }
                            CoroutineScope(Dispatchers.Default).launch {
                                channel.send(it != null)
                            }
                        }
                    }
                }

                platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized -> {
                    Log.d("", "tracking allowed")
                    CoroutineScope(Dispatchers.Default).launch {
                        appTracerConfigurator.init(analyticReports, crashReports)
                        channel.send(true)
                    }
                }

                platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusRestricted,
                platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusDenied -> {
                    Log.d("", "tracking not allowed")
                    CoroutineScope(Dispatchers.Default).launch {
                        appTracerConfigurator.stop()
                        channel.send(true)
                    }
                }
            }
            val trackingRequestedOrAllowed = channel.receive()
            Log.d("", "request iteration - result $trackingRequestedOrAllowed")
            Log.d("", "request iteration - closing channel")
            if (trackingRequestedOrAllowed) {
                // After getting some result - closing channel
                channel.close()
            } else {
                // Did not get any response, maybe system was busy with some other dialog.
                // Will retry to ask for tracking permissing
                delay(1.seconds)
            }
        }
    }

    val databasePreferences = koinInject<DatabasePreferenceAccessor>()
    val backupBackgroundJob = koinInject<BackupBackgroundJob>()
    LaunchedEffect(Unit) {
        val autoBackup = databasePreferences.autoBackupFlow.first()
        if (autoBackup) {
            backupBackgroundJob.launchPeriodically(databasePreferences.autoBackupPeriodFlow.first().days)
        }
    }

    val syncStatusProvider = koinInject<SynchronizationStatusProvider>()
    LaunchedEffect(Unit) {
        val autoSync = syncPreferenceAccessor.autoSyncEnabledFlow.first()
        if (autoSync) {
            val hoursPeriod = syncPreferenceAccessor.autoSyncPeriodFlow.first().toHours()
            val wifiOnly = syncPreferenceAccessor.autoSyncWifiOnlyFlow.first()
            syncStatusProvider.runPeriodically(hoursPeriod, wifiOnly)
        }
    }

    App()
}

lateinit var nsUncaughtExceptionHandler: (exception: NSException, attributes: Map<String, String>) -> Unit
