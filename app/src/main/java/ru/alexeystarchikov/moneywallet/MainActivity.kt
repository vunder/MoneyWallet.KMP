package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.AnimatedVectorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import androidx.work.WorkInfo
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewActivity
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListActivity
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.DashboardFragment
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.onScanActivityResult
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.loanCalculator.LoanCalculatorActivity
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.main_screen.accounts.AccountListFragment
import ru.alexeystarchikov.moneywallet.main_screen.budgets.BudgetListFragment
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.presentation.MainScreenBackHandler
import ru.alexeystarchikov.moneywallet.main_screen.schedule.ScheduledTransactionListFragment
import ru.alexeystarchikov.moneywallet.map.MapViewActivity
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataReceivingNotification
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataSendingNotification
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.util.Date
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import javax.inject.Named

val LocalBillingHelper =
    staticCompositionLocalOf<BillingHelper> { error("No BillingHelper provided") }
val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

@AndroidEntryPoint
class MainActivity : ComposableActivityBase(), MenuProvider {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    @Named("GenericSync")
    lateinit var authWrapper: AuthLayerWrapper

    @Inject
    lateinit var appUpdateCheck: AppUpdateCheck

    @Inject
    lateinit var appStoreCheck: AppStoreCheck

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var dashboardStorage: DashboardTotalsStorage

    private lateinit var viewPager: ViewPager2
    private lateinit var prevMenuItem: MenuItem
    private var syncMenuItem: MenuItem? = null
    private val mEventsReceiver = EventsReceiver()
    private lateinit var billingHelper: BillingHelper
    private var notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper.onActivityResult(requestCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data, preferenceAccessor.isProVersion)
    }

    override fun onSettingContent(savedInstanceState: Bundle?) {
        GlobalBus.post(SharedDataSendingNotification(false))
        GlobalBus.post(SharedDataReceivingNotification(false))

        mEventsReceiver.subscribe<SharedDataSendingNotification> {
            onSharedDataSendingNotification(it)
        }
        mEventsReceiver.subscribe<SharedDataReceivingNotification> {
            onSharedDataReceivingNotification(it)
        }

        PreferencesHelper.fillDefaultValues(applicationContext, database)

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
                PreferencesHelper.restoreValues(
                    this,
                    database.optionDao.all,
                    database.openHelper.writableDatabase,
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

        billingHelper = BillingHelper(this).apply {
            setOnPurchaseListener {
                preferenceAccessor.fulfillProVersion(it)
            }
        }

//        val navigation = findViewById<BottomNavigationView>(R.id.main_navigation)
//        navigation.setOnItemSelectedListener { menuItem: MenuItem -> changeCurrentTab(menuItem.itemId) }
//        viewPager = findViewById(R.id.fragment_container_main)
//        viewPager.registerOnPageChangeCallback(object : OnPageChangeCallback() {
//            override fun onPageSelected(position: Int) {
//                lastPress = 0
//                backpressToast?.cancel()
//                if (::prevMenuItem.isInitialized) prevMenuItem.isChecked =
//                    false else navigation.menu.getItem(0).isChecked = false
//                navigation.menu.getItem(position).isChecked = true
//                prevMenuItem = navigation.menu.getItem(position)
//            }
//        })
//        setupViewPager()
//        if (savedInstanceState != null) {
//            if (savedInstanceState.containsKey(SELECTED_TAB_ID)) {
//                changeCurrentTab(savedInstanceState.getInt(SELECTED_TAB_ID))
//            }
//        } else if (intent?.extras?.containsKey(SELECTED_TAB_ID) == true) {
//            viewPager.currentItem = intent.extras!!.getInt(SELECTED_TAB_ID, 0)
//        }

        if (preferenceAccessor.syncEnabled) {
            authWrapper.initialize(this, false)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && !NotificationManagerCompat.from(this).areNotificationsEnabled()
        )
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        if (preferenceAccessor.autoRunDatabaseCheck)
            DatabaseMaintenanceWorker.runPeriodically(this)
        ScheduledTransactionsWorker.runPeriodically(this)
        checkForUpdate(this)

//        startActivity(Intent(this, SettingsActivity::class.java).apply {
//            putExtra("navigateTo", "sync_preferences")
//            putExtra("scrollTo", "sync_notifications")
//        })
        if (savedInstanceState == null && intent?.dataString == "SCAN_QR_CODE") {
            if (preferenceAccessor.isProVersion) {
                startScanQrCode(this)
            } else {
                AlertDialog.Builder(this)
                    .setTitle(R.string.prefs_purchase_unlock_title)
                    .setMessage(R.string.qrcode_not_available_in_free_version)
                    .setPositiveButton(R.string.dialog_purchase) { _, _ ->
//                        mBillingHelper = BillingHelper(this)
//                            .setOnPurchaseListener {
//                                PreferencesHelper.fulfillProVersion(this, it)
//                                if (it) startScanQrCode(this)
//                                mBillingHelper = null
//                            }
//                            .also { it.purchaseProVersion() }
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        } else {
            val prefs = getSharedPreferences("analytics_data", MODE_PRIVATE)
            if (prefs.getLong("ever_asked", 0L) == 0L) {
                AlertDialog.Builder(this)
                    .setTitle(R.string.prefs_app_analytics)
                    .setMessage(R.string.prefs_app_analytics_collect_warning)
                    .setPositiveButton(R.string.prefs_app_analytics_collect) { _, _ ->
                        preferenceAccessor.sendAnalytics = true
                        preferenceAccessor.crashReports = true
                        preferenceAccessor.autoSendCrashReports = false
                        prefs.edit().putLong("ever_asked", Date().time).apply()
                    }
                    .setNegativeButton(R.string.prefs_app_analytics_ignore) { _, _ ->
                        preferenceAccessor.sendAnalytics = false
                        preferenceAccessor.crashReports = false
                        preferenceAccessor.autoSendCrashReports = false
                        prefs.edit().putLong("ever_asked", Date().time).apply()
                    }
                    .show()
            }
        }

        addOnNewIntentListener { intent ->
            billingHelper.onNewIntent(intent)
            supportFragmentManager.fragments.firstOrNull { it is DashboardFragment }?.let {
                (it as DashboardFragment).onNewIntent(intent)
            }
        }
    }

    @Composable
    override fun ScreenContent() {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        CompositionLocalProvider(
            LocalBillingHelper provides billingHelper,
            LocalSnackbarHostState provides snackbarHostState
        ) {
            MainScreenBackHandler(preferenceAccessor)

            MainNavigation(
                navController = navController,
                onGoBack = {
                    if (!navController.popBackStack())
                        onBackPressedDispatcher.onBackPressed()
                }
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(SELECTED_TAB_ID, viewPager.currentItem)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.main_top_menu, menu)
        syncMenuItem = menu.findItem(R.id.synchronize)
        syncMenuItem?.isVisible = preferenceAccessor.syncEnabled

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    authWrapper.state.collect {
                        syncMenuItem?.isEnabled = it == AuthState.SignedIn
                    }
                }
                launch {
                    SynchronizationWorker.getWorkInfosFlow(this@MainActivity)
                        .collect {
                            val hasRunning =
                                it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }

                            (syncMenuItem?.icon as? AnimatedVectorDrawable)?.let { iconDrawable ->
                                if (hasRunning && !iconDrawable.isRunning)
                                    iconDrawable.start()
                                else if (!hasRunning && iconDrawable.isRunning)
                                    iconDrawable.stop()
                            }
                            syncMenuItem?.isEnabled = !hasRunning
                        }
                }
            }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        lastPress = 0
        backpressToast?.cancel()
        return when (menuItem.itemId) {
            R.id.synchronize -> {
                try {
                    val info = SynchronizationWorker.getWorkInfos(this)
                    if (info.any { it.state == WorkInfo.State.RUNNING }) {
                        Snackbar.make(
                            findViewById<View>(android.R.id.content).rootView,
                            "Already running sync",
                            Snackbar.LENGTH_LONG
                        )
                            .show()
                        return true
                    }
                } catch (ignored: ExecutionException) {
                }

                SynchronizationWorker.launchOnce(
                    this,
                    userId = authWrapper.userId,
                    authHeader = authWrapper.authHeader,
                    wifiOnly = false
                )

                true
            }

            R.id.main_top_menu_calendar -> {
                val calendarIntent = Intent(this, CalendarViewActivity::class.java)
                startActivity(calendarIntent)
                true
            }

            R.id.main_top_menu_catalogs -> {
                val catalogsIntent = Intent(this, CatalogsActivity::class.java)
                startActivity(catalogsIntent)
                true
            }

            R.id.main_top_menu_reports -> {
                val reportsIntent = Intent(this, ReportsActivity::class.java)
                startActivity(reportsIntent)
                true
            }

            R.id.main_top_menu_currencies -> {
                val currenciesIntent = Intent(this, CurrencyListActivity::class.java)
                startActivity(currenciesIntent)
                true
            }

            R.id.main_top_menu_settings -> {
                val settingsIntent = Intent(this, SettingsActivity::class.java)
                startActivity(settingsIntent)
                true
            }

            R.id.main_top_menu_loan_calculator -> {
                val loanCalculatorIntent = LoanCalculatorActivity.newIntent(this)
                startActivity(loanCalculatorIntent)
                true
            }

            R.id.main_top_menu_map -> {
                startActivity(Intent(this, MapViewActivity::class.java))
                true
            }

            R.id.main_top_menu_about -> {
                val appAboutActivity = newIntent(this)
                startActivity(appAboutActivity)
                true
            }

            else -> false
        }
    }

    override fun onResume() {
        super.onResume()

        sharedDataTitle = getString(R.string.prefs_shared_data_message_title)
        sharedDataSendingAndReceiving =
            getString(R.string.prefs_shared_data_sending_and_receiving_data)
        sharedDataSending = getString(R.string.prefs_shared_data_sending_data)
        sharedDataReceiving = getString(R.string.prefs_shared_data_receiving_data)

        syncMenuItem?.isVisible = preferenceAccessor.syncEnabled
        syncMenuItem?.isEnabled = authWrapper.currentState == AuthState.SignedIn
        (syncMenuItem?.icon as? AnimatedVectorDrawable)?.stop()
    }

    private var lastPress: Long = 0
    private var backpressToast: Toast? = null

    private var sending = false
    private var receiving = false
    private var sharedDataTitle: String = ""
    private var sharedDataSendingAndReceiving: String = ""
    private var sharedDataReceiving: String = ""
    private var sharedDataSending: String = ""

    private fun onSharedDataSendingNotification(syncNotification: SharedDataSendingNotification) {
        sending = syncNotification.active
        refreshSharedDataNotification()
    }

    private fun onSharedDataReceivingNotification(syncNotification: SharedDataReceivingNotification) {
        receiving = syncNotification.active
        refreshSharedDataNotification()
    }

    private var sharedDataToast: Toast? = null

    private fun refreshSharedDataNotification() {
        var message = ""
        if (receiving && sending) {
            message = sharedDataSendingAndReceiving
        } else if (receiving) {
            message += sharedDataReceiving
        } else if (sending) {
            message += sharedDataSending
        }
        if (message.isNotBlank()) {
            val mainHandler = Handler(mainLooper)
            mainHandler.post {
                if (sharedDataToast == null)
                    sharedDataToast = Toast.makeText(applicationContext, "", Toast.LENGTH_SHORT)
                sharedDataToast?.setText("$sharedDataTitle $message")
                sharedDataToast?.show()
            }
        } else {
//            sharedDataToast?.cancel()
            sharedDataToast = null
        }
    }

    private fun setupViewPager() {
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun createFragment(position: Int): Fragment =
                when (position) {
                    0 -> DashboardFragment.newInstance()
                    1 -> AccountListFragment.newInstance()
                    2 -> ScheduledTransactionListFragment.newInstance()
                    3 -> BudgetListFragment.newInstance()
                    else -> DashboardFragment.newInstance()
                }

            override fun getItemCount(): Int = 4
        }
    }

    private fun checkForUpdate(activity: Activity) {
        if (BuildConfig.DEBUG)
            return

        lifecycleScope.launch {
            appUpdateCheck.checkForUpdate(activity)
        }
    }

    companion object {
        private const val SELECTED_TAB_ID = "SELECTED_TAB_ID"

        fun scrollToScheduleIntent(context: Context) =
            Intent(context, MainActivity::class.java).apply {
                putExtra(SELECTED_TAB_ID, 2)
            }
    }
}
