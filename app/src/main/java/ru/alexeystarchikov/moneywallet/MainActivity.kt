package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.android.inject
import org.koin.core.qualifier.named
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.onScanActivityResult
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppRateDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.MainScreenBackHandler
import ru.alexeystarchikov.moneywallet.presentation.SendingCrashReportsDialog
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.CrashReportProcessingRequest
import ru.alexeystarchikov.moneywallet.services.notifications.models.CrashReportSendFailureNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.CrashReportSendingNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.CrashReportSentNotification
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.util.Date

val LocalBillingHelper =
    staticCompositionLocalOf<BillingHelper> { error("No BillingHelper provided") }
val LocalSubscriptionHelper =
    staticCompositionLocalOf<SubscriptionHelper> { error("No SubscriptionHelper provided") }
val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

class MainActivity : ComposableActivityBase() {
    private val database: MoneyWalletDatabase by inject()

    private val authWrapper: AuthLayerWrapper by inject(named("GenericSync"))

    private val appUpdateCheck: AppUpdateCheck by inject()

    private val appStoreCheck: AppStoreCheck by inject()

    private val confirmationsPreferenceAccessor: ConfirmationsPreferenceAccessor by inject()
    private val analyticsPreferenceAccessor: AnalyticsPreferenceAccessor by inject()
    private val databasePreferenceAccessor: DatabasePreferenceAccessor by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()
    private val securityPreferenceAccessor: SecurityPreferenceAccessor by inject()
    private var passwordProtection = false
    private var lockInBackground = false

    private val dashboardStorage: DashboardTotalsStorage by inject()

    private val purchaseService: PurchaseService by inject()
    private val licenseService: LicenseService by inject()
    private val appReviewLauncher: AppReviewLauncher by inject()
    private val appRateStorage: AppRateStorage by inject()
    private val appRate: AppRate by inject()
    private val screenLogger: ScreenLogger by inject()

    private val shouldShowDialog by lazy { appRateStorage.changesFlow.map { appRate.shouldShowRateDialog() } }

    private lateinit var billingHelper: BillingHelper
    private lateinit var subscriptionHelper: SubscriptionHelper
    private var notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val crashReportsEventsReceiver = EventsReceiver()
    private val exitConfirmationCancellationFlow = MutableStateFlow(0)
    private fun cancelExitConfirmation() = exitConfirmationCancellationFlow.update { it + 1 }

    @Deprecated("")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper.onActivityResult(requestCode, data)
        subscriptionHelper.onActivityResult(requestCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data)
    }

    override fun onSettingContent(savedInstanceState: Bundle?) {
        PreferencesHelper.fillDefaultValues(applicationContext as App, database)

        if (!appStoreCheck.checkCurrentStore(this)) {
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
                            data = Uri.parse("$prefix://details?id=$packageName")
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
                        CrashesHelper.logError(
                            ex,
                            "appStoreCheck.checkCurrentStore.openStore",
                            props
                        )
                    }
                }
                .setNegativeButton(R.string.dialog_ignore, null)
                .show()
        }

        if (PreferencesHelper.isReadyToRestore(this)) {
            database.recreate(this.application)
            try {
                val preferencesToRestore = getKoin().getAll<PreferenceBackupRestore>()
                PreferencesHelper.restoreValues(
                    this,
                    database.optionDao.all,
                    database.openHelper.writableDatabase,
                    preferencesToRestore,
                    dashboardStorage
                )
            } catch (exception: java.lang.IllegalStateException) {
                CrashesHelper.logError(exception, "MainActivity.isReadyToRestore")
                val helper = DatabaseHelper.DbHelper(this, "moneywallet.sqlite", null, DB_VERSION)
                val database = helper.writableDatabase
                database.execSQL("pragma user_version=0")
                database.close()
                helper.close()
                triggerRebirth(this, MainActivity::class.java)
                finish()
                return
            }
            WidgetHelper.updateAllWidgets(this, true)
            PreferencesHelper.restoreDone(this)
        }

        billingHelper = BillingHelper(this)
        subscriptionHelper = SubscriptionHelper(
            purchaseService = purchaseService,
            licenseService = licenseService,
            authWrapper = authWrapper,
            scope = lifecycleScope
        )
        if (savedInstanceState == null) {
            billingHelper.onNewIntent(intent)
            subscriptionHelper.onNewIntent(intent)
        }

        CoroutineScope(Dispatchers.IO).launch {
            if (syncPreferenceAccessor.syncEnabledFlow.first()) {
                authWrapper.initialize(this@MainActivity, false)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && !NotificationManagerCompat.from(this).areNotificationsEnabled()
        )
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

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
            startScanQrCode(this)
        } else {
            val prefs = getSharedPreferences("analytics_data", MODE_PRIVATE)
            if (prefs.getLong("ever_asked", 0L) == 0L) {
                AlertDialog.Builder(this)
                    .setTitle(R.string.prefs_app_analytics)
                    .setMessage(R.string.prefs_app_analytics_collect_warning)
                    .setPositiveButton(R.string.prefs_app_analytics_collect) { _, _ ->
                        CoroutineScope(Dispatchers.IO).launch {
                            analyticsPreferenceAccessor.setSendAnalytics(true)
                            analyticsPreferenceAccessor.setCrashReports(true)
                            analyticsPreferenceAccessor.setAutoSendCrashReports(false)
                            prefs.edit().putLong("ever_asked", Date().time).apply()
                        }
                    }
                    .setNegativeButton(R.string.prefs_app_analytics_ignore) { _, _ ->
                        CoroutineScope(Dispatchers.IO).launch {
                            analyticsPreferenceAccessor.setSendAnalytics(false)
                            analyticsPreferenceAccessor.setCrashReports(false)
                            analyticsPreferenceAccessor.setAutoSendCrashReports(false)
                            prefs.edit().putLong("ever_asked", Date().time).apply()
                        }
                    }
                    .show()
            }
        }

        addOnNewIntentListener { intent ->
            billingHelper.onNewIntent(intent)
            subscriptionHelper.onNewIntent(intent)
        }

        runBlocking {
            passwordProtection = securityPreferenceAccessor.passwordProtectionFlow.first()
            lockInBackground = securityPreferenceAccessor.lockInBackgroundFlow.first()
        }
    }

    @Composable
    override fun ScreenContent() {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val showCrashReportsDialog = remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            lifecycleScope.launch {
                navController.currentBackStackEntryFlow.collect {
                    navController.previousBackStackEntry?.let { prev ->
                        screenLogger.pageEnd(prev.destination.route ?: "")
                    }
                    cancelExitConfirmation()
                    Log.d("", "main-navigation=${it.destination.route}")
                    screenLogger.pageStart(it.destination.route ?: "", it.destination.route ?: "")
                }
            }
            launch {
                securityPreferenceAccessor.passwordProtectionFlow.collect {
                    passwordProtection = it
                }
            }
            launch {
                securityPreferenceAccessor.lockInBackgroundFlow.collect {
                    lockInBackground = it
                }
            }
        }

        CrashDialogWrapper(state = showCrashReportsDialog)

        DisposableEffect(Unit) {
            crashReportsEventsReceiver.unsubscribe()
            crashReportsEventsReceiver.subscribe<CrashReportProcessingRequest> {
                showCrashReportsDialog.value = true
            }
            crashReportsEventsReceiver.subscribe<CrashReportSendingNotification> {
                snackbarHostState.showSnackbar(
                    message = this@MainActivity.getString(R.string.crash_before_sending),
                    duration = SnackbarDuration.Short,
                    withDismissAction = true
                )
            }
            crashReportsEventsReceiver.subscribe<CrashReportSentNotification> {
                snackbarHostState.showSnackbar(
                    message = this@MainActivity.getString(R.string.crash_sent_succeeded, it.id),
                    duration = SnackbarDuration.Short,
                    withDismissAction = true
                )
            }
            crashReportsEventsReceiver.subscribe<CrashReportSendFailureNotification> {
                snackbarHostState.showSnackbar(
                    message = this@MainActivity.getString(R.string.crash_sent_failed),
                    duration = SnackbarDuration.Short,
                    withDismissAction = true
                )
            }
            onDispose {
                crashReportsEventsReceiver.unsubscribe()
            }
        }

//        DisposableEffect(Unit) {
//            val listener = Consumer<Intent> {
//                navController.handleDeepLink(it)
//            }
//            addOnNewIntentListener(listener)
//            onDispose {
//                removeOnNewIntentListener(listener)
//            }
//        }

        val showAppRateDialog = remember { mutableStateOf(false) }
        AppRateDialogWrapper(showAppRateDialog)
        LaunchedEffect(Unit) {
            shouldShowDialog.collect {
                if (it && !showAppRateDialog.value)
                    showAppRateDialog.value = true
            }
        }

        CompositionLocalProvider(
            LocalBillingHelper provides billingHelper,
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
                    navController = navController,
                    usePinProtection = passwordProtection && (isRoot || lockInBackground),
                    onGoBack = {
                        if (!navController.navigateUp())
                            onBackPressedDispatcher.onBackPressed()
                    },
                    tabChangeCallBack = ::cancelExitConfirmation
                )
            } else if (intent.dataString.isNullOrBlank()) {
                // Going "back" when opening from the main icon and the app is already in the background
                LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    @Composable
    private fun CrashDialogWrapper(state: MutableState<Boolean>) {
        if (state.value) {
            SendingCrashReportsDialog(
                onDismiss = { state.value = false },
                onSendClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        analyticsPreferenceAccessor.setAutoSendCrashReports(false)
                        analyticsPreferenceAccessor.setCrashReports(true)
                        state.value = false
                    }
                },
                onDoNotSendClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        analyticsPreferenceAccessor.setCrashReports(false)
                        state.value = false
                    }
                },
                onAlwaysSendClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        analyticsPreferenceAccessor.setAutoSendCrashReports(true)
                        state.value = false
                    }
                },
            )
        }
    }

    @Composable
    private fun AppRateDialogWrapper(state: MutableState<Boolean>) {
        if (state.value) {
            AppRateDialog(
                onDismiss = { state.value = false },
                onLaunchReview = {
                    state.value = false
                    appReviewLauncher.launchReview(this)
                },
                onDeclineReview = {
                    state.value = false
                    appRateStorage.setAgreeShowDialog(false)
                },
                onReviewLater = {
                    state.value = false
                    appRateStorage.setRemindInterval()
                }
            )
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
