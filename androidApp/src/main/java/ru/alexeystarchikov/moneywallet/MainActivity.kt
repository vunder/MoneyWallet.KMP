package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.onScanActivityResult
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialog
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.presentation.MainScreenBackHandler
import ru.alexeystarchikov.moneywallet.navigation.DeepLinkParser
import ru.alexeystarchikov.moneywallet.navigation.rememberAppBackStack
import ru.alexeystarchikov.moneywallet.navigation.screenInfo
import ru.alexeystarchikov.moneywallet.navigation.topEntries
import ru.alexeystarchikov.moneywallet.presentation.AppAnalyticsDialogWrapper
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService

class MainActivity : ComposableActivityBase() {
    private val authWrapper: AuthLayerWrapper by inject(named("GenericSync"))

    private val appUpdateCheck: AppUpdateCheck by inject()

    private val appStoreCheck: AppStoreCheck by inject()

    private val confirmationsPreferenceAccessor: ConfirmationsPreferenceAccessor by inject()
    private val analyticsPreferenceAccessor: AnalyticsPreferenceAccessor by inject()
    private val databasePreferenceAccessor: DatabasePreferenceAccessor by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()
    private val securityPreferenceAccessor: SecurityPreferenceAccessor by inject()
    private val scanQrCodeLauncher: ScanQrCodeLauncher by inject()
    private val appAnalytics: AppAnalytics by inject()
    private var passwordProtection = false
    private var lockInBackground = false

    private val appRateStorage: AppRateStorage by inject()
    private val appRate: AppRate by inject()
    private val serverLicenseService: ServerLicenseService by inject()
    private val licenseService: LicenseService by inject()
    private val crashLogger: CrashLogger by inject()
    private lateinit var subscriptionHelper: ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper

    private val exitConfirmationCancellationFlow = MutableStateFlow(0)
    private fun cancelExitConfirmation() = exitConfirmationCancellationFlow.update { it + 1 }
    private val eventReceiver = EventsReceiver()

    override fun onCreate(savedInstanceState: Bundle?) {
        // A deep link started as a new task (widgets, notifications, shortcuts) replaces the task,
        // as Navigation 2 did, instead of stacking another instance of this activity
        val flags = intent.flags
        if (savedInstanceState == null && DeepLinkParser.restartsTask(
                uri = intent.dataString,
                newTask = flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0,
                clearTask = flags and Intent.FLAG_ACTIVITY_CLEAR_TASK != 0
            )
        ) {
            startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        super.onCreate(savedInstanceState)
    }

    @Deprecated("")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        subscriptionHelper.onActivityResult(requestCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data)
    }

    private val wrongStoreDialogOpen = mutableStateOf(false)

    override fun onSettingContent(savedInstanceState: Bundle?) {
        setActivityProvider { this }

        if (!appStoreCheck.checkCurrentStore(this)) {
            wrongStoreDialogOpen.value = true
            AlertDialog.Builder(this)
                .setTitle("App store is invalid")
                .setMessage("Looks like application was installed from the wrong application store. You need to install it from the ${BuildConfig.FLAVOR} store\nPlease create database backup before reinstalling the app")
                .setPositiveButton("Reinstall") { _, _ ->
                    val prefix = if (BuildConfig.FLAVOR.lowercase() == "huawei")
                        "appmarket"
                    else
                        "market"
                    val intentPackage = if (BuildConfig.FLAVOR.lowercase() == "huawei")
                        "com.huawei.appmarket"
                    else
                        "com.android.vending"
                    try {
                        Intent().apply {
                            action = Intent.ACTION_VIEW
                            data = "$prefix://details?id=$packageName".toUri()
                            setPackage(intentPackage)
                        }.let {
                            if (it.resolveActivity(this@MainActivity.packageManager) != null)
                                this@MainActivity.startActivity(it)
                        }
                    } catch (ex: Exception) {
                        val props = mutableMapOf(
                            "prefix" to prefix,
                            "package" to intentPackage
                        )
                        crashLogger.logError(
                            ex,
                            "appStoreCheck.checkCurrentStore.openStore",
                            props
                        )
                    }
                }
                .setNegativeButton(R.string.dialog_ignore, null)
                .setOnDismissListener { wrongStoreDialogOpen.value = false }
                .show()
        }

        subscriptionHelper = ru.alexeystarchikov.moneywallet.helpers.AndroidSubscriptionHelper(
            context = applicationContext,
            purchaseService = serverLicenseService,
            licenseService = licenseService,
            authWrapper = authWrapper,
            scope = lifecycleScope,
            crashLogger = crashLogger
        )
        if (savedInstanceState == null) {
            subscriptionHelper.onNewIntent(intent)
        }

        val coroutineScope = CoroutineScope(Dispatchers.IO)
        coroutineScope.launch {
            if (syncPreferenceAccessor.syncEnabledFlow.first()) {
                authWrapper.initialize(false)
            }
        }
        coroutineScope.launch {
            securityPreferenceAccessor.passwordProtectionFlow.collect {
                passwordProtection = it
            }
        }
        coroutineScope.launch {
            securityPreferenceAccessor.lockInBackgroundFlow.collect {
                lockInBackground = it
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            if (databasePreferenceAccessor.autoRunDatabaseCheckFlow.first())
                DatabaseMaintenanceWorker.runPeriodically(this@MainActivity)
        }
        ScheduledTransactionsWorker.runPeriodically(this)
        checkForUpdate(this)

//        startActivity(Intent(this, SettingsActivity::class.java).apply {
//            putExtra("navigateTo", "sync_preferences")
//            putExtra("scrollTo", "sync_notifications")
//        })
        if (savedInstanceState == null && intent?.dataString == "SCAN_QR_CODE") {
            scanQrCodeLauncher.startScanQrCode()
        }

        addOnNewIntentListener { intent ->
            subscriptionHelper.onNewIntent(intent)
        }

        runBlocking {
            passwordProtection = securityPreferenceAccessor.passwordProtectionFlow.first()
            lockInBackground = securityPreferenceAccessor.lockInBackgroundFlow.first()
        }
    }

    @Composable
    override fun ScreenContent() {
        val toastManager = remember { ToastManager() }

        val permissionsController = koinInject<PermissionsController>()
        LaunchedEffect(Unit) {
            permissionsController.requestNotificationsPermissions()
        }

        // A deep link intent (widget, notification, shortcut) opens on top of the main screen
        val backStack = rememberAppBackStack(intent?.dataString)
        val snackbarHostState = remember { SnackbarHostState() }
        val databaseUpdateVersion = remember { mutableStateOf("") }

        LaunchedEffect(Unit) {
            eventReceiver.unsubscribe()
            eventReceiver.subscribe<ToastMessageEvent> { message ->
                CoroutineScope(Dispatchers.Main).launch {
                    toastManager.showToast(message.message, message.toastDurationType)
                }
            }
            eventReceiver.subscribe<ShowSnackbarMessageEvent> {
                val result = snackbarHostState.showSnackbar(
                    message = it.message,
                    actionLabel = it.action,
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed)
                    it.onAction.invoke()
            }
            eventReceiver.subscribe<DatabaseMigrationStart> {
                databaseUpdateVersion.value = it.version
            }
            eventReceiver.subscribe<DatabaseMigrationFinish> { databaseUpdateVersion.value = "" }
        }

        LaunchedEffect(backStack) {
            lifecycleScope.launch {
                topEntries(backStack).collect {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    cancelExitConfirmation()
                    val screen = screenInfo(it)
                    val argumentsValues = screen.arguments
                        .map { a -> "${a.key}=${a.value}" }
                        .joinToString(", ")
                    Log.d("", "main-navigation=${screen.route} | $argumentsValues")
                    appAnalytics.trackScreen(
                        name = screen.route.replace(BuildConfig.APPLICATION_ID, "").trim('.'),
                        properties = screen.arguments
                    )
                }
            }
        }

        val startupDialogs = koinViewModel<StartupDialogs>()
        val startupDialogsState by startupDialogs.state.collectAsState()
        val database = koinInject<IMoneyWalletDatabase>()
        LaunchedEffect(Unit) {
            startupDialogs.checkDatabaseUpdate(database)
            startupDialogs.check(
                StartupDialog.AnalyticsConsent,
                analyticsPreferenceAccessor.everAskedForTracking.take(1).map { !it }
            )
            // The check outlives the activity when it is recreated, so it must not refer to it
            val appRate = appRate
            startupDialogs.check(
                StartupDialog.AppRate,
                appRateStorage.changesFlow.map { appRate.shouldShowRateDialog() }
            )
        }
        LaunchedEffect(wrongStoreDialogOpen.value) {
            startupDialogs.setOpen(StartupDialog.WrongStore, wrongStoreDialogOpen.value)
        }
        LaunchedEffect(databaseUpdateVersion.value) {
            startupDialogs.setOpen(
                StartupDialog.DatabaseUpdate,
                databaseUpdateVersion.value.isNotBlank()
            )
        }

        if (startupDialogsState.isVisible(StartupDialog.AnalyticsConsent))
            AppAnalyticsDialogWrapper(
                onClose = { startupDialogs.setOpen(StartupDialog.AnalyticsConsent, false) }
            )
        if (startupDialogsState.isVisible(StartupDialog.AppRate))
            AppRateDialogWrapper(onClose = { startupDialogs.setOpen(StartupDialog.AppRate, false) })

        if (databaseUpdateVersion.value.isNotBlank() &&
            startupDialogsState.isVisible(StartupDialog.DatabaseUpdate)
        ) {
            AlertDialog(
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                ),
                title = { Text(this.getString(R.string.notifications_db_update_title)) },
                text = {
                    Text(
                        this.getString(
                            R.string.notifications_db_update_message,
                            databaseUpdateVersion.value
                        )
                    )
                },
                confirmButton = {},
                onDismissRequest = { databaseUpdateVersion.value = "" }
            )
        }

        CompositionLocalProvider(
            LocalSubscriptionHelper provides subscriptionHelper,
            LocalSnackbarHostState provides snackbarHostState
        ) {
            val isRoot = remember { this.isTaskRoot }
            Log.d("", "isRoot=$isRoot dataString=${intent.dataString}")

            if (isRoot) {
                val state =
                    confirmationsPreferenceAccessor.exitConfirmationFlow.collectAsState(true)
                MainScreenBackHandler(state, exitConfirmationCancellationFlow)
            }

            if (isRoot || !intent.dataString.isNullOrBlank()) {
                MainNavigation(
                    backStack = backStack,
                    usePinProtection = passwordProtection && (isRoot || lockInBackground),
                    launchUri = intent.dataString,
                    startupDialogs = startupDialogs,
                    onGoBack = { onBackPressedDispatcher.onBackPressed() },
                    tabChangeCallBack = ::cancelExitConfirmation
                )
            } else if (intent.dataString.isNullOrBlank()) {
                // Going "back" when opening from the main icon and the app is already in the background
                LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    private fun checkForUpdate(activity: Activity) {
        if (BuildConfig.DEBUG)
            return

        lifecycleScope.launch {
            appUpdateCheck.checkForUpdate(activity)
        }
    }
}
