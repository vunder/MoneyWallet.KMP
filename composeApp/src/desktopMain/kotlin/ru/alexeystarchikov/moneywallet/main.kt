package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packFloats
import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberNotification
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
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.core.qualifier.named
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

@OptIn(FlowPreview::class)
fun main() {
    initKoin()
    val theme: Theme
    val useDynamicColors: Boolean
    val koin = KoinPlatform.getKoin()
    runBlocking {
        val appPrefs = koin.get<ApplicationPreferenceAccessor>()
        val language = appPrefs.languageFlow.first()
        if (language != "System" && language != "Default" && language.contains('-')) {
            val parts = language.split('-')
            java.util.Locale.setDefault(java.util.Locale(parts[0], parts[1]))
        }

        theme = appPrefs.themeFlow.first()
//        useDynamicColors = appPrefs.useDynamicColorFlow.first()
    }

//    System.setProperty(
//        "apple.awt.application.appearance",
//        when (theme) {
//            Theme.System -> "system"
//            Theme.Dark -> "dark"
//            Theme.Light -> "light"
//        }
//    )

    val syncPreferenceAccessor = koin.get<SynchronizationPreferenceAccessor>()
    val transactionsWatcherService = TransactionsWatcherService(
        koin.get<IMoneyWalletDatabase>(),
        koin.get<ApplicationPreferenceAccessor>(),
        koin.get<SynchronizationPreferenceAccessor>(),
        koin.get<TransactionPreferenceAccessor>(),
        koin.get<DashboardTotalsStorage>(),
        currentPlatform,
        koin.get<WidgetHelper>(),
        koin.get<SynchronizationStatusProvider>()
    )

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
            if (connectivity.status().isConnected) {
                val authWrapper = koin.getOrNull<AuthLayerWrapper>(named("GenericSync"))
                if (authWrapper?.initialize(false) == true && syncPreferenceAccessor.autoSyncEnabledFlow.first()) {
                    koin.get<SynchronizationStatusProvider>().manualLaunch(
                        authUserId = authWrapper.userId,
                        authHeader = authWrapper.authHeader
                    )
                }
            } else {
                // Not connected. Waiting for the connection
                connectivity.statusUpdates.filter { it.isConnected }.take(1).collect {
                    val authWrapper = koin.getOrNull<AuthLayerWrapper>(named("GenericSync"))
                    if (authWrapper?.initialize(false) == true && syncPreferenceAccessor.autoSyncEnabledFlow.first()) {
                        koin.get<SynchronizationStatusProvider>().manualLaunch(
                            authUserId = authWrapper.userId,
                            authHeader = authWrapper.authHeader
                        )
                    }
                }
            }
        }
    }

    application {
        FileKit.init(appId = "moneywallet")

        val trayState = rememberTrayState()
        val notification = rememberNotification("Notification", "Message from MyApp!")

        Tray(
            icon = painterResource(Res.drawable.ic_icon),
            state = trayState,
            menu = {
                Item(
                    "Foo",
                    onClick = {
                        trayState.sendNotification(notification)
                        GlobalBus.post(
                            InformationNotification(
                                title = "tray",
                                message = "foo"
                            )
                        )
                    }
                )
                Item(
                    "Exit",
                    onClick = ::exitApplication
                )
            }
        )

        val trayEventReceiver = remember { EventsReceiver() }

        trayEventReceiver.subscribe<InformationNotification> {
//            val tray = SystemTray.getSystemTray()
//            val image = Toolkit.getDefaultToolkit().createImage("ic_icon.webp")
//            val trayIcon = TrayIcon(image, "Desktop Notification")
//            tray.add(trayIcon)
//            trayIcon.displayMessage(it.title, it.message, TrayIcon.MessageType.INFO)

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

        val windowState = rememberWindowState(
            placement = windowPlacement,
            isMinimized = windowIsMinimized,
            position = windowPosition,
            size = windowSize
        )

        LaunchedEffect(windowState) {
            snapshotFlow { windowState.placement }
                .debounce(300)
                .collect { placement ->
                    Log.d("MainWindow", "placement=${placement}")
                    windowStateDataStore.edit {
                        it[stringPreferencesKey("placement")] = placement.name
                    }
                }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.isMinimized }
                .debounce(300)
                .collect { isMinimized ->
                    Log.d("MainWindow", "isMinimized=${isMinimized}")
                    windowStateDataStore.edit {
                        it[booleanPreferencesKey("isMinimized")] = isMinimized
                    }
                }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.position }
                .debounce(300)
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
                .debounce(300)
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
                transactionsWatcherService.destroy()
                exitApplication()
            },
            state = windowState,
            title = "Money Wallet",
            icon = painterResource(Res.drawable.ic_icon)
        ) {
            MenuBar {
                Menu("Foo") {
                    Item(text = "Test", icon = painterResource(Res.drawable.ic_icon)) {
                        trayState.sendNotification(notification)
                        GlobalBus.post(
                            InformationNotification(
                                title = "menu",
                                message = "foo"
                            )
                        )
                    }
                }
            }

            App()
        }
    }
}