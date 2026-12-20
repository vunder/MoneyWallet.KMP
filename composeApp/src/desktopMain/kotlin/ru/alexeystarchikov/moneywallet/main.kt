package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packFloats
import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.jordond.connectivity.Connectivity
import io.github.vinceglb.filekit.FileKit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.AppVersionUpdateSuggestion
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialog
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk
import ru.alexeystarchikov.moneywallet.preferences.database.application.recoverInterruptedRestore
import ru.alexeystarchikov.moneywallet.presentation.AppAnalyticsDialogWrapper
import ru.alexeystarchikov.moneywallet.presentation.VersionUpdateDialog
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import java.awt.Desktop
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** How long What's new waits for the version check, so that a slow network doesn't hold it back. */
private val VERSION_CHECK_TIMEOUT = 5.seconds

@OptIn(FlowPreview::class)
fun main() {
    initKoin()
    val koin = KoinPlatform.getKoin()
    runBlocking {
        recoverInterruptedRestore(koin.get(), koin.get())
        val appPrefs = koin.get<ApplicationPreferenceAccessor>()
        val language = appPrefs.languageFlow.first()
        if (language != "System" && language != "Default" && language.contains('-')) {
            val parts = language.split('-')
            java.util.Locale.setDefault(java.util.Locale(parts[0], parts[1]))
        }
        // Analytics
        val analyticsPreferenceAccessor = koin.get<AnalyticsPreferenceAccessor>()
        val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
        val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
        val appTracerConfigurator = koin.get<AppTracerConfigurator>()
        appTracerConfigurator.init(analyticReports, crashReports)
    }
    Runtime.getRuntime().addShutdownHook(object : Thread() {
        override fun run() {
            runBlocking {
                MeasureSdk.sendAppExit()
            }
        }
    })

//    System.setProperty(
//        "apple.awt.application.appearance",
//        when (theme) {
//            Theme.System -> "system"
//            Theme.Dark -> "dark"
//            Theme.Light -> "light"
//        }
//    )

    val syncPreferenceAccessor = koin.get<SynchronizationPreferenceAccessor>()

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
            GlobalBus.post(ShowSnackbarMessageEvent("Billing is not available yet on desktop"))
        }
    }

    val windowStateDataStore = koin.get<DataStoreFactory>().create("window_state")
    val windowPlacement: WindowPlacement
    val windowIsMinimized: Boolean
    val windowPosition: WindowPosition
    val windowSize: DpSize
    runBlocking {
        val data = windowStateDataStore.data.first()
        windowPlacement =
            data[stringPreferencesKey("placement")]?.let { WindowPlacement.valueOf(it) }
                ?: WindowPlacement.Floating
        windowIsMinimized = data[booleanPreferencesKey("isMinimized")] ?: false
        windowPosition = data[longPreferencesKey("position")]?.let {
            WindowPosition(
                unpackFloat1(it).dp,
                unpackFloat2(it).dp
            )
        } ?: WindowPosition.PlatformDefault
        windowSize = data[longPreferencesKey("size")]?.let {
            DpSize(
                unpackFloat1(it).dp,
                unpackFloat2(it).dp
            )
        } ?: DpSize(800.dp, 800.dp)
    }

    CoroutineScope(Dispatchers.IO).launch {
        if (syncPreferenceAccessor.syncEnabledFlow.first()) {
            val connectivity = koin.get<Connectivity>()
            val autoSyncWifiOnlyFlow = syncPreferenceAccessor.autoSyncWifiOnlyFlow.first()
            if (connectivity.status().isConnected) {
                val authWrapper = koin.getOrNull<AuthLayerWrapper>(named("GenericSync"))
                if (authWrapper?.initialize(false) == true && syncPreferenceAccessor.autoSyncEnabledFlow.first()) {
                    koin.get<SynchronizationStatusProvider>().singleAutoLaunch(
                        authUserId = authWrapper.userId,
                        authHeader = authWrapper.authHeader,
                        wifiOnly = autoSyncWifiOnlyFlow
                    )
                }
            } else {
                // Not connected. Waiting for the connection
                connectivity.statusUpdates.filter { it.isConnected }.take(1).collect {
                    val authWrapper = koin.getOrNull<AuthLayerWrapper>(named("GenericSync"))
                    if (authWrapper?.initialize(false) == true && syncPreferenceAccessor.autoSyncEnabledFlow.first()) {
                        koin.get<SynchronizationStatusProvider>().singleAutoLaunch(
                            authUserId = authWrapper.userId,
                            authHeader = authWrapper.authHeader,
                            wifiOnly = autoSyncWifiOnlyFlow
                        )
                    }
                }
            }
        }
    }

    if (System.getProperty("os.name").indexOf("Mac") > -1) {
        Desktop.getDesktop().setOpenURIHandler { uri ->
            ExternalUriHandler.onNewUri(uri.uri.toString())
        }
//    } else {
//        ExternalUriHandler.onNewUri(args.getOrNull(0).toString())
    }

    application {
        FileKit.init(appId = "moneywallet")

        val trayState = rememberTrayState()
        Tray(
            icon = painterResource(Res.drawable.ic_icon),
            state = trayState,
//            menu = {
//                Item(
//                    "Exit",
//                    onClick = ::exitApplication
//                )
//            }
        )

        val trayEventReceiver = remember { EventsReceiver() }
        LaunchedEffect(Unit) {
            trayEventReceiver.subscribe<InformationNotification> {
                Log.d("MAIN", "InformationNotification. Title=${it.title} Message=${it.message}")
                trayState.sendNotification(
                    Notification(
                        title = it.title,
                        message = it.message,
                        type = Notification.Type.Info
                    )
                )
            }
            trayEventReceiver.subscribe<WarningNotification> {
                Log.d("MAIN", "WarningNotification. Title=${it.title} Message=${it.message}")
                trayState.sendNotification(
                    Notification(
                        title = it.title,
                        message = it.message,
                        type = Notification.Type.Warning
                    )
                )
            }
            trayEventReceiver.subscribe<ErrorNotification> {
                Log.d("MAIN", "ErrorNotification. Title=${it.title} Message=${it.message}")
                trayState.sendNotification(
                    Notification(
                        title = it.title,
                        message = it.message,
                        type = Notification.Type.Error
                    )
                )
            }
        }

        val windowState = rememberWindowState(
            placement = windowPlacement,
            isMinimized = windowIsMinimized,
            position = windowPosition,
            size = windowSize
        )

        LaunchedEffect(windowState) {
            snapshotFlow { windowState.placement }
                .debounce(300.milliseconds)
                .collect { placement ->
                    Log.d("MainWindow", "placement=${placement}")
                    windowStateDataStore.edit {
                        it[stringPreferencesKey("placement")] = placement.name
                    }
                }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.isMinimized }
                .debounce(300.milliseconds)
                .collect { isMinimized ->
                    Log.d("MainWindow", "isMinimized=${isMinimized}")
                    windowStateDataStore.edit {
                        it[booleanPreferencesKey("isMinimized")] = isMinimized
                    }
                }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.position }
                .debounce(300.milliseconds)
                .filter { !windowState.isMinimized && windowState.placement == WindowPlacement.Floating }
                .collect { position ->
                    Log.d("MainWindow", "position=${position}")
                    windowStateDataStore.edit {
                        it[longPreferencesKey("position")] =
                            packFloats(position.x.value, position.y.value)
                    }
                }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.size }
                .debounce(300.milliseconds)
                .filter { !windowState.isMinimized && windowState.placement == WindowPlacement.Floating }
                .collect { size ->
                    Log.d("MainWindow", "size=${size}")
                    windowStateDataStore.edit {
                        it[longPreferencesKey("size")] =
                            packFloats(size.width.value, size.height.value)
                    }
                }
        }
        Window(
            onCloseRequest = {
                exitApplication()
            },
            state = windowState,
            title = "Money Wallet",
            icon = painterResource(Res.drawable.ic_icon)
        ) {
            setComposeWindowProvider { window }
            window.addWindowFocusListener(object : WindowFocusListener {
                override fun windowGainedFocus(p0: WindowEvent?) {
                    Log.d("WindowFocusListener", "windowGainedFocus")
                    MeasureSdk.sendAppForegroundEvent()
                }

                override fun windowLostFocus(p0: WindowEvent?) {
                    Log.d("WindowFocusListener", "windowLostFocus")
                    MeasureSdk.sendAppBackgroundEvent()
                }
            })
//            window.addWindowListener(object : WindowListener {
//                override fun windowOpened(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowOpened")
//                }
//
//                override fun windowClosing(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowClosing")
//                }
//
//                override fun windowClosed(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowClosed")
//                }
//
//                override fun windowIconified(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowIconified")
//                }
//
//                override fun windowDeiconified(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowDeiconified")
//                }
//
//                override fun windowActivated(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowActivated")
//                }
//
//                override fun windowDeactivated(p0: WindowEvent?) {
//                    Log.d("WindowListener", "windowDeactivated")
//                }
//            })

            val startupDialogs = koinViewModel<StartupDialogs>()
            val startupDialogsState by startupDialogs.state.collectAsState()
            var versionUpdateInfo by remember { mutableStateOf<AppVersionUpdateSuggestion?>(null) }
            val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
            val appUpdateCheck = koinInject<AppUpdateCheck>()
            LaunchedEffect(Unit) {
                startupDialogs.check(
                    StartupDialog.AnalyticsConsent,
                    analyticsPreferenceAccessor.everAskedForTracking.take(1).map { !it }
                )
                startupDialogs.check(
                    StartupDialog.VersionUpdate,
                    flow {
                        versionUpdateInfo = withContext(Dispatchers.IO) { appUpdateCheck.checkForUpdate() }
                        emit(versionUpdateInfo != null)
                    },
                    timeout = VERSION_CHECK_TIMEOUT
                )
            }

            if (startupDialogsState.isVisible(StartupDialog.AnalyticsConsent))
                AppAnalyticsDialogWrapper(
                    onClose = { startupDialogs.setOpen(StartupDialog.AnalyticsConsent, false) }
                )

            versionUpdateInfo
                ?.takeIf { startupDialogsState.isVisible(StartupDialog.VersionUpdate) }
                ?.let {
                    val close = { startupDialogs.setOpen(StartupDialog.VersionUpdate, false) }
                    VersionUpdateDialog(
                        it.currentVersion,
                        it.newVersion,
                        onUpdate = {
                            koin.get<AppServices>().openUrl(it.url)
                            close()
                        },
                        onDismiss = close
                    )
                }

            App(startupDialogs)
        }
    }
}
