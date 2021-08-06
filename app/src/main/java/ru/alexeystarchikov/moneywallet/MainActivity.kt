package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender.SendIntentException
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.TaskStackBuilder
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import androidx.work.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.requestUpdateFlow
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.Crashes
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.AppAboutActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountListFragment
import ru.alexeystarchikov.moneywallet.budgets.BudgetListFragment
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewActivity
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListActivity
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataReceivingNotification
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataSendingNotification
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.util.*
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class MainActivity : AppCompatActivity(), OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var cloudService: CloudService

    private lateinit var viewPager: ViewPager2
    private lateinit var prevMenuItem: MenuItem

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

    //    private BroadcastReceiver mPowerKeyReceiver;
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (application as App).appComponent.inject(this)

        eventBus.consumeReplayQueue(EventQueue.SHARED_DATA_SEND_EVENT)
            .doOnNext(::onSharedDataSendingNotification).subscribe()
        eventBus.consumeReplayQueue(EventQueue.SHARED_DATA_RECEIVE_EVENT)
            .doOnNext(::onSharedDataReceivingNotification).subscribe()

        PreferencesHelper.fillDefaultValues(applicationContext)
        AppThemeHelper.changeTheme(this)
        AppLanguageHelper.changeLanguage(this)
        if (PreferencesHelper.isReadyToRestore(this)) {
            mDatabase.recreate(this.application)
            try {
                PreferencesHelper.restoreValues(
                    this,
                    mDatabase.optionDao.all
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
            updateAllWidgets(this)
            PreferencesHelper.restoreDone(this)
        }
        setContentView(R.layout.activity_main)
        PreferenceManager.getDefaultSharedPreferences(applicationContext)
            .registerOnSharedPreferenceChangeListener(this)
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

        if (intent?.extras?.getBoolean(SIGN_IN_ID, false) == true) {
            if (!msalWrapper.initialize(this, true)) {
                val msalChannel = Channel<AuthState>()
                val scope = CoroutineScope(Dispatchers.IO + Job())
                scope.launch {
                    var unknownCounter = 0
                    msalWrapper.state
                        .filter { state ->
                            if (state == AuthState.Unknown && unknownCounter == 0) {
                                // Skipping first Unknown as an  initial state
                                // Next one could be an error
                                ++unknownCounter
                                false
                            } else
                                state == AuthState.NeedToSignIn || state == AuthState.SignedIn
                        }
                        .collect { state ->
                            msalChannel.send(state)
                            this.cancel()
                        }
                }
                scope.launch {
                    if (msalChannel.receive() == AuthState.SignedIn) {
                        SynchronizationWorker.launchOnce(
                            this@MainActivity,
                            msalWrapper.userId,
                            msalWrapper.authHeader
                        )
                        finish()
                    }
                }
            }
            intent?.removeExtra(SIGN_IN_ID)
        } else if (PreferencesHelper.getSyncEnabled(this))
            msalWrapper.initialize(this, false)

        if (intent?.extras?.containsKey(SUPPORT_REQUEST_ID) == true) {
            val messageBuilder = StringBuilder()
            when (intent?.extras?.getString(SUPPORT_REQUEST_ID)) {
                "BackgroundSync" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("Error while checking server license")
                        .appendLine("UserId=${intent?.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent?.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
                "LicenseInvalid" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("License was not approved")
                        .appendLine("UserId=${intent?.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent?.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
            }
            messageBuilder
                .appendLine("App ${BuildConfig.VERSION_NAME}")
                .append("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} ")
                .append(if (PreferencesHelper.isProVersion(this@MainActivity)) "Pro" else "(NoPro)")

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                type = "plain/text"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
                )
                putExtra(Intent.EXTRA_TEXT, messageBuilder.toString())
            }
            startActivity(Intent.createChooser(emailIntent, "Send email..."))
            intent?.removeExtra(SUPPORT_REQUEST_ID)
            finish()
        }

        if (intent?.extras?.getBoolean(SHARED_DATA_SIGN_IN, false) == true) {
            CoroutineScope(Dispatchers.IO + Job()).launch {
                cloudService.signOut()
                if (cloudService.init()) {
                    val quota = cloudService.getQuota()
                    if (quota.remaining <= 10_000_000) {
                        //show insufficient space message
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(R.string.onedrive_insufficient_space_title)
                            .setMessage(
                                getString(
                                    R.string.onedrive_insufficient_space_message,
                                    quota.remaining / 1024.0 / 1024.0
                                )
                            )
                            .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://onedrive.live.com/?v=managestorage")
                                    )
                                )
                                finish()
                            }
                            .show()
                    }
                }
            }
            intent?.removeExtra(SHARED_DATA_SIGN_IN)
        }

        if (!intent?.extras?.getString(SCHEDULE_SYNC, "").isNullOrBlank()) {
            SynchronizationWorker.launchOnce(this, scheduleSyncState = intent?.extras?.getString(SCHEDULE_SYNC) ?: "")
            intent?.removeExtra(SCHEDULE_SYNC)
            finish()
        }

        createDatabaseCheckWorker(this)
        checkForUpdate(this)

//        startActivity(Intent(this, SettingsActivity::class.java).apply {
//            putExtra("navigateTo", "sync_preferences")
//        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(SELECTED_TAB_ID, viewPager.currentItem)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_top_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        lastPress = 0
        backpressToast?.cancel()
        return when (item.itemId) {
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
            else -> super.onOptionsItemSelected(item)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("VisibleForTests")
    override fun onSharedPreferenceChanged(
        sharedPreferences: SharedPreferences,
        key: String
    ) {
        when (key) {
            "app_theme" ->                 //Recreating app main activity when changing theme
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()
            "app_language" -> {
                val res = resources
                val dm = res.displayMetrics
                val conf = res.configuration
                val lang = sharedPreferences.getString(key, "System")
                conf.locale =
                    if (!lang.isNullOrBlank() && lang != "System") Locale(lang) else Resources.getSystem().configuration.locale
                res.updateConfiguration(conf, dm)
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()
            }
            "crash_reports_enabled" -> Crashes.setEnabled(
                sharedPreferences.getBoolean(
                    key,
                    true
                )
            )
            "crash_reports_auto_send" -> {
                val autoSend = sharedPreferences.getBoolean(key, false)
                if (autoSend) {
                    Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
                } else {
                    getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit()
                        .remove(Crashes.PREF_KEY_ALWAYS_SEND).apply()
                }
            }
            "analytics_enabled" -> Analytics.setEnabled(
                sharedPreferences.getBoolean(
                    key,
                    true
                )
            )
        }
    }

    override fun onResume() {
        super.onResume()

        sharedDataTitle = getString(R.string.prefs_shared_data_message_title)
        sharedDataSendingAndReceiving =
            getString(R.string.prefs_shared_data_sending_and_receiving_data)
        sharedDataSending = getString(R.string.prefs_shared_data_sending_data)
        sharedDataReceiving = getString(R.string.prefs_shared_data_receiving_data)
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
        if (PreferencesHelper.getAppExitConfirmation(this)) {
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
        refreshsharedDataNotification()
    }

    private fun onSharedDataReceivingNotification(syncNotification: SharedDataReceivingNotification) {
        receiving = syncNotification.active
        refreshsharedDataNotification()
    }

    private var sharedDataToast: Toast? = null

    private fun refreshsharedDataNotification() {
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
            override fun createFragment(position: Int): Fragment {
                when (position) {
                    0 -> return DashboardFragment.newInstance()
                    1 -> return AccountListFragment.newInstance()
                    2 -> return ScheduledTransactionListFragment.newInstance()
                    3 -> return BudgetListFragment.newInstance()
                }
                return DashboardFragment.newInstance()
            }

            override fun getItemCount(): Int {
                return 4
            }
        }
    }

    private fun createDatabaseCheckWorker(context: Context) {
        var policy = ExistingPeriodicWorkPolicy.KEEP
        try {
            val info = WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(DatabaseMaintenanceWorker.JOB_UNIQUE_NAME).get()
            if (info.isEmpty() || info.last().state.isFinished) {
                policy = ExistingPeriodicWorkPolicy.KEEP
            } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                return
            }
        } catch (ignored: ExecutionException) {
            policy = ExistingPeriodicWorkPolicy.REPLACE
        } catch (ignored: InterruptedException) {
            policy = ExistingPeriodicWorkPolicy.REPLACE
        }
        val now = Calendar.getInstance(Locale.getDefault())
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.resetTime()
        calendar[Calendar.HOUR_OF_DAY] = 12
        if (now.after(calendar)) calendar.add(Calendar.DATE, 1)
        val scheduleRequest =
            PeriodicWorkRequest.Builder(
                DatabaseMaintenanceWorker::class.java,
                7,
                TimeUnit.DAYS
            )
                .setInitialDelay(
                    calendar.timeInMillis - now.timeInMillis,
                    TimeUnit.MILLISECONDS
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DatabaseMaintenanceWorker.JOB_UNIQUE_NAME,
            policy,
            scheduleRequest
        )
    }

    private fun checkForUpdate(activity: Activity) {
        if (BuildConfig.DEBUG)
            return

        lifecycleScope.launch {
            val appUpdateManager = AppUpdateManagerFactory.create(activity)
            appUpdateManager.requestUpdateFlow()
                .filter { it is AppUpdateResult.Available }
                .map { it as AppUpdateResult.Available }
                .collect {
                    if (!activity.isFinishing && it.updateInfo.isUpdateTypeAllowed(
                            AppUpdateType.FLEXIBLE
                        )
                    ) {
                        try {
                            it.startFlexibleUpdate(activity, 1)
                        } catch (e: SendIntentException) {
//                                CrashesHelper.logError(e, "checkForUpdate.addOnSuccessListener");
                        }
                    }
                }
        }
    }

    companion object {
        const val SELECTED_TAB_ID = "SELECTED_TAB_ID"
        const val SIGN_IN_ID = "SIGN-IN"
        const val SCHEDULE_SYNC = "SCHEDULE_SYNC"
        const val SYNC_REPLACE_DATA_FROM_SERVER = "SYNC_REPLACE_DATA_FROM_SERVER"
        const val SYNC_NORMAL = "SYNC_NORMAL"
        const val SUPPORT_REQUEST_ID = "SupportRequest"
        const val SHARED_DATA_SIGN_IN = "SHARED_DATA_SIGN_IN"
    }
}
