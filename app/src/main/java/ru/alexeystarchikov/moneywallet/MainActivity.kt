package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.AnimatedVectorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.transition.Explode
import android.view.*
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import androidx.work.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.AppAboutActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountListFragment
import ru.alexeystarchikov.moneywallet.budgets.BudgetListFragment
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewActivity
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListActivity
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataReceivingNotification
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataSendingNotification
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.util.*
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import javax.inject.Named

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), MenuProvider {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    @Named("Sync")
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var appUpdateCheck: AppUpdateCheck

    @Inject
    lateinit var appStoreCheck: AppStoreCheck

    private lateinit var viewPager: ViewPager2
    private lateinit var prevMenuItem: MenuItem
    private var syncMenuItem: MenuItem? = null
    private val mEventsReceiver = EventsReceiver()
    private var mBillingHelper: BillingHelper? = null
    private var notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mBillingHelper?.onActivityResult(requestCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data)
    }

    private fun changeCurrentTab(id: Int): Boolean {
        when (id) {
            R.id.main_navigation_review -> {
                viewPager.currentItem = 0
                return true
            }
            R.id.main_navigation_accounts -> {
                viewPager.currentItem = 1
                return true
            }
            R.id.main_navigation_schedule -> {
                viewPager.currentItem = 2
                return true
            }
            R.id.main_navigation_budgets -> {
                viewPager.currentItem = 3
                return true
            }
        }
        return false
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                newBase ?: this.applicationContext
            )
        )
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        ActivityNewIntentHelper.onNewIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val fade = Explode()
        val decor = window.decorView
        fade.excludeTarget(decor.findViewById<View>(R.id.action_bar_container), true)
        fade.excludeTarget(android.R.id.statusBarBackground, true)
        fade.excludeTarget(android.R.id.navigationBarBackground, true)
        window.requestFeature(Window.FEATURE_CONTENT_TRANSITIONS)
        window.enterTransition = fade
        window.exitTransition = fade

        GlobalBus.post(SharedDataSendingNotification(false))
        GlobalBus.post(SharedDataReceivingNotification(false))

        mEventsReceiver.subscribe<SharedDataSendingNotification> {
            onSharedDataSendingNotification(it)
        }
        mEventsReceiver.subscribe<SharedDataReceivingNotification> {
            onSharedDataReceivingNotification(it)
        }

        PreferencesHelper.fillDefaultValues(applicationContext, database)
        AppThemeHelper.changeTheme(this)

        if (!appStoreCheck.checkCurrentStore(this)) {
            AlertDialog.Builder(this)
                .setTitle("App store is invalid")
                .setMessage("Looks like application was installed from the wrong application store. You need to install it from the ${BuildConfig.FLAVOR} store\nPlease create database backup before reinstalling the app")
                .setPositiveButton("Reinstall") { _, _ ->
                    val prefix = if (BuildConfig.FLAVOR.lowercase() == "google")
                        "market"
                    else
                        "appmarket"
                    this.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("$prefix://details?id=$packageName")
                        )
                    )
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
                    database.openHelper.writableDatabase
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
            WidgetHelper.updateAllWidgets(this)
            PreferencesHelper.restoreDone(this)
        }
        setContentView(R.layout.activity_main)
        val navigation = findViewById<BottomNavigationView>(R.id.main_navigation)
        navigation.setOnItemSelectedListener { menuItem: MenuItem -> changeCurrentTab(menuItem.itemId) }
        viewPager = findViewById(R.id.fragment_container_main)
        viewPager.registerOnPageChangeCallback(object : OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                lastPress = 0
                backpressToast?.cancel()
                if (::prevMenuItem.isInitialized) prevMenuItem.isChecked =
                    false else navigation.menu.getItem(0).isChecked = false
                navigation.menu.getItem(position).isChecked = true
                prevMenuItem = navigation.menu.getItem(position)
            }
        })
        setupViewPager()
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(SELECTED_TAB_ID)) {
                changeCurrentTab(savedInstanceState.getInt(SELECTED_TAB_ID))
            }
        } else if (intent?.extras?.containsKey(SELECTED_TAB_ID) == true) {
            viewPager.currentItem = intent.extras!!.getInt(SELECTED_TAB_ID, 0)
        }

        addMenuProvider(this)

        if (PreferencesHelper.getSyncEnabled(this)) {
            msalWrapper.initialize(this, false)
            lifecycleScope.launch {
                msalWrapper.state.collect {
                    syncMenuItem?.isEnabled = it == AuthState.SignedIn
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && !NotificationManagerCompat.from(this).areNotificationsEnabled()
        )
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        DatabaseMaintenanceWorker.runPeriodically(this)
        ScheduledTransactionsWorker.runPeriodically(this)
        checkForUpdate(this)

        SynchronizationWorker.getWorkInfosLiveData(this)
            .observe(this) {
                val hasRunning = it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }

                (syncMenuItem?.icon as? AnimatedVectorDrawable)?.let { iconDrawable ->
                    if (hasRunning && !iconDrawable.isRunning)
                        iconDrawable.start()
                    else if (!hasRunning && iconDrawable.isRunning)
                        iconDrawable.stop()
                }
                syncMenuItem?.isEnabled = !hasRunning
            }

//        startActivity(Intent(this, SettingsActivity::class.java).apply {
//            putExtra("navigateTo", "database_preferences")
//            putExtra("scrollTo", "saved_backups")
//        })
        if (savedInstanceState == null && intent?.dataString == "SCAN_QR_CODE") {
            if (PreferencesHelper.isProVersion(this)) {
                startScanQrCode(this)
            } else {
                AlertDialog.Builder(this)
                    .setTitle(R.string.prefs_purchase_unlock_title)
                    .setMessage(R.string.qrcode_not_available_in_free_version)
                    .setPositiveButton(R.string.dialog_purchase) { _, _ ->
                        mBillingHelper = BillingHelper(this)
                            .setOnPurchaseListener {
                                PreferencesHelper.fulfillProVersion(this, it)
                                if (it) startScanQrCode(this)
                                mBillingHelper = null
                            }
                            .also { it.purchaseProVersion() }
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY) {
                if (PreferencesHelper.getAppExitConfirmation(this@MainActivity)) {
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastPress > 5000) {
                        backpressToast = Toast.makeText(
                            baseContext,
                            R.string.prefs_confirmations_app_exit_toast,
                            Toast.LENGTH_LONG
                        )
                        backpressToast?.show()
                        lastPress = currentTime
                    } else {
                        backpressToast?.cancel()
                        lastPress = 0
                        onBackPressedDispatcher.onBackPressed()
                    }
                } else {
                    onBackPressedDispatcher.onBackPressed()
                }
            }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(SELECTED_TAB_ID, viewPager.currentItem)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.main_top_menu, menu)
        syncMenuItem = menu.findItem(R.id.synchronize)
        syncMenuItem?.isVisible = PreferencesHelper.getSyncEnabled(this)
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

        syncMenuItem?.isVisible = PreferencesHelper.getSyncEnabled(this)
        syncMenuItem?.isEnabled = msalWrapper.currentState == AuthState.SignedIn
        (syncMenuItem?.icon as? AnimatedVectorDrawable)?.stop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // https://stackoverflow.com/a/59281069/3859542
            val fragmentName = "f" + viewPager.currentItem
            var fragment = supportFragmentManager.findFragmentByTag(fragmentName)
            if (fragment is OnBackPressed) {
                if (!fragment.onBackPressed()) return true
            }
            for (fmFragment in supportFragmentManager.fragments) {
                if (fmFragment.isInLayout) {
                    if (fmFragment is OnBackPressed) {
                        if (!fmFragment.onBackPressed()) return true
                    }
                }
            }
            fragment = supportFragmentManager.findFragmentById(R.id.fragment_container_main)
            if (fragment is OnBackPressed) {
                if (!fragment.onBackPressed()) return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private var lastPress: Long = 0
    private var backpressToast: Toast? = null

    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            && PreferencesHelper.getAppExitConfirmation(this)
        ) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastPress > 5000) {
                backpressToast = Toast.makeText(
                    baseContext,
                    R.string.prefs_confirmations_app_exit_toast,
                    Toast.LENGTH_LONG
                )
                backpressToast?.show()
                lastPress = currentTime
            } else {
                backpressToast?.cancel()
                super.onBackPressed()
            }
        } else {
            super.onBackPressed()
        }
    }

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
