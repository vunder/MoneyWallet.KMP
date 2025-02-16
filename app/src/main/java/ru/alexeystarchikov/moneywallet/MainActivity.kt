package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppRestoreType
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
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
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppAnalyticsDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppRateDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.MainScreenBackHandler
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import sh.measure.android.Measure

val LocalSubscriptionHelper =
    staticCompositionLocalOf<SubscriptionHelper> { error("No SubscriptionHelper provided") }
val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

class MainActivity : ComposableActivityBase() {
    private val database: MoneyWalletDatabase by inject()
    private val customReportStorageProvider: CustomReportStorageProvider by inject()

    private val authWrapper: AuthLayerWrapper by inject(named("GenericSync"))

    private val appUpdateCheck: AppUpdateCheck by inject()

    private val appStoreCheck: AppStoreCheck by inject()

    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor by inject()
    private val confirmationsPreferenceAccessor: ConfirmationsPreferenceAccessor by inject()
    private val analyticsPreferenceAccessor: AnalyticsPreferenceAccessor by inject()
    private val databasePreferenceAccessor: DatabasePreferenceAccessor by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()
    private val securityPreferenceAccessor: SecurityPreferenceAccessor by inject()
    private val appTracerConfigurator: AppTracerConfigurator by inject()
    private var passwordProtection = false
    private var lockInBackground = false
    private var sendAnalyticsData = false

    private val dashboardStorage: DashboardTotalsStorage by inject()

    private val purchaseService: PurchaseService by inject()
    private val licenseService: LicenseService by inject()
    private val appReviewLauncher: AppReviewLauncher by inject()
    private val appRateStorage: AppRateStorage by inject()
    private val appRate: AppRate by inject()

    private val shouldShowDialog by lazy { appRateStorage.changesFlow.map { appRate.shouldShowRateDialog() } }

    private lateinit var subscriptionHelper: SubscriptionHelper
    private var notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val exitConfirmationCancellationFlow = MutableStateFlow(0)
    private fun cancelExitConfirmation() = exitConfirmationCancellationFlow.update { it + 1 }
    private val eventReceiver = EventsReceiver()

    @Deprecated("")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        subscriptionHelper.onActivityResult(requestCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data)
    }

    override fun onSettingContent(savedInstanceState: Bundle?) {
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

        val readyToRestore = runBlocking { applicationPreferenceAccessor.isReadyToRestore() }
        if (readyToRestore) {
            val restoreType = runBlocking { applicationPreferenceAccessor.restoreType() }
            database.recreate(this.application)
            try {
                val preferencesToRestore = getKoin().getAll<PreferenceBackupRestore>()
                runBlocking {
                    PreferencesHelper.restoreValues(
                        customReportStorageProvider,
                        database.optionDao.all,
                        database.openHelper.writableDatabase,
                        preferencesToRestore,
                        dashboardStorage
                    )
                }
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
            runBlocking {
                applicationPreferenceAccessor.restoreDone()
            }
            when (restoreType) {
                AppRestoreType.DatabaseRestore ->
                    Toast.makeText(
                        this@MainActivity,
                        R.string.prefs_restore_restore_success,
                        Toast.LENGTH_LONG
                    ).show()

                AppRestoreType.DatabaseReset ->
                    Toast.makeText(
                        this@MainActivity,
                        R.string.prefs_database_reset_complete,
                        Toast.LENGTH_LONG
                    ).show()

                else -> {}
            }
        }

        subscriptionHelper = SubscriptionHelper(
            purchaseService = purchaseService,
            licenseService = licenseService,
            authWrapper = authWrapper,
            scope = lifecycleScope
        )
        if (savedInstanceState == null) {
            subscriptionHelper.onNewIntent(intent)
        }

        val coroutineScope = CoroutineScope(Dispatchers.IO)
        coroutineScope.launch {
            if (syncPreferenceAccessor.syncEnabledFlow.first()) {
                authWrapper.initialize(this@MainActivity, false)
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
        coroutineScope.launch {
            analyticsPreferenceAccessor.sendAnalyticsFlow.collect {
                sendAnalyticsData = it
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
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            eventReceiver.unsubscribe()
            eventReceiver.subscribe<ShowSnackbarMessageEvent> {
                val result = snackbarHostState.showSnackbar(
                    message = it.message,
                    actionLabel = it.action,
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed)
                    it.onAction.invoke()
            }
        }

        LaunchedEffect(Unit) {
            lifecycleScope.launch {
                navController.currentBackStackEntryFlow.collect {
//                    navController.previousBackStackEntry?.let { prev ->
//                        screenLogger.pageEnd(prev.destination.route ?: "")
//                    }
                    cancelExitConfirmation()
                    Log.d("", "main-navigation=${it.destination.route}")
                    if (sendAnalyticsData)
                        Measure.trackScreenView(
                            it.destination.route?.replace(
                                BuildConfig.APPLICATION_ID,
                                ""
                            )?.trim('.') ?: ""
                        )
                }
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

        val showAnalyticsDialog = remember { mutableStateOf(false) }
        AppAnalyticsDialogWrapper(showAnalyticsDialog)
        LaunchedEffect(Unit) {
            analyticsPreferenceAccessor.everAskedForTracking
                .collect {
                    if (!it && !showAnalyticsDialog.value)
                        showAnalyticsDialog.value = true
                }
        }

        val showAppRateDialog = remember { mutableStateOf(false) }
        AppRateDialogWrapper(showAppRateDialog)
        LaunchedEffect(Unit) {
            shouldShowDialog.collect {
                if (it && !showAppRateDialog.value)
                    showAppRateDialog.value = true
            }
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
    private fun AppAnalyticsDialogWrapper(state: MutableState<Boolean>) {
        if (state.value) {
            AppAnalyticsDialog(
                onAgree = {
                    state.value = false
                    CoroutineScope(Dispatchers.IO).launch {
                        analyticsPreferenceAccessor.setSendAnalytics(true)
                        analyticsPreferenceAccessor.setCrashReports(true)
                        analyticsPreferenceAccessor.setEverAskedForTracking(true)
                        appTracerConfigurator.init(
                            context = this@MainActivity,
                            analyticReports = true,
                            crashReports = true
                        )
                    }
                },
                onDisagree = {
                    state.value = false
                    CoroutineScope(Dispatchers.IO).launch {
                        analyticsPreferenceAccessor.setSendAnalytics(false)
                        analyticsPreferenceAccessor.setCrashReports(false)
                        analyticsPreferenceAccessor.setEverAskedForTracking(true)
                        appTracerConfigurator.stop()
                    }
                }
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
                    CoroutineScope(Dispatchers.IO).launch {
                        appRateStorage.setAgreeShowDialog(false)
                    }
                },
                onReviewLater = {
                    state.value = false
                    CoroutineScope(Dispatchers.IO).launch {
                        appRateStorage.setRemindInterval()
                    }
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
