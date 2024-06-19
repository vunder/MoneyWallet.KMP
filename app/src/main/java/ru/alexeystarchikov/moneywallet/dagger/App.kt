package ru.alexeystarchikov.moneywallet.dagger

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.content.Context
import android.content.DialogInterface
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import androidx.hilt.work.HiltWorkerFactory
import androidx.preference.PreferenceManager
import androidx.work.Configuration
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.AbstractCrashesListener
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.model.ErrorReport
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAccountWidget
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAccountWidgets
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.appRate.AppRate
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.dialogs.PINDialogFragment
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.MapsHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.StoreHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.notifications.initNotifications
import ru.alexeystarchikov.moneywallet.services.SharedDataService
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import java.lang.ref.WeakReference
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltAndroidApp
open class App : Application(),
    ActivityLifecycleCallbacks,
    SharedPreferences.OnSharedPreferenceChangeListener,
    Configuration.Provider {

    private var mActivity: WeakReference<Activity?>? = null
    private var mTransactionsWatcherService: TransactionsWatcherService? = null
    private var sharedDataService: SharedDataService? = null
    private var activitiesRunning = 0
    private val mSyncFlow = MutableSharedFlow<Long>()
    private val transactionChangeFlow = MutableSharedFlow<Long>()
    private val changedAccounts = mutableSetOf<UUID>()
    private var job4Sync: Job? = null
    private var job4Changes: Job? = null
    private val mEventsReceiver = EventsReceiver()

    @Inject
    lateinit var licenseService: LicenseService

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mWrapper: CloudService

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var appPreferenceAccessor: ApplicationPreferenceAccessor

    @Inject
    lateinit var dashboardTotalsStorage: DashboardTotalsStorage

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        // AppCenter
        Crashes.setListener(createCrashesListener())
        AppCenter.start(
            this,
            BuildConfig.AppCenterSecret,
            Analytics::class.java,
            Crashes::class.java
        )
        // Configuring crashes and analytics
        val prefs = getSharedPreferences("analytics_data", Context.MODE_PRIVATE)
        if (prefs.getLong("ever_asked", 0L) != 0L) {
            preferenceAccessor.sendAnalytics = preferenceAccessor.sendAnalytics
            preferenceAccessor.crashReports = preferenceAccessor.crashReports
            preferenceAccessor.autoSendCrashReports = preferenceAccessor.autoSendCrashReports
        }

        StoreHelper.configure(this)

        registerActivityLifecycleCallbacks(this)

        CoroutineScope(Dispatchers.IO).launch {
            licenseService.init(this@App)
        }

        // Initializing notifications
        initNotifications()

        PreferenceManager.getDefaultSharedPreferences(this)
            .registerOnSharedPreferenceChangeListener(this)

        subscribe()

        triggerWidgetsOnAppUpdate(this)

        MapsHelper.initialize(applicationContext)
    }

    override fun onTerminate() {
        PreferenceManager.getDefaultSharedPreferences(this)
            .unregisterOnSharedPreferenceChangeListener(this)
        super.onTerminate()

        sharedDataService?.destroy()
        sharedDataService = null
        mTransactionsWatcherService?.destroy()
        mTransactionsWatcherService = null
        unregisterActivityLifecycleCallbacks(this)
        unsubscribe()
    }

    val activity: Activity?
        get() = mActivity?.get()

    private var createdActivityHash = 0

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        mActivity = WeakReference(activity)
        createdActivityHash = activity.hashCode()
    }

    override fun onActivityStarted(activity: Activity) {
        var runReviewCheck = false
        if (activitiesRunning == 0) {
            // app went from background
            if (preferenceAccessor.passwordProtection) {
                val pin = preferenceAccessor.passwordPin
                if (pin.isBlank()) {
                    preferenceAccessor.passwordProtection = false
                    runReviewCheck = true
                } else if (activity is FragmentActivity) {
                    val fragmentManager = activity.supportFragmentManager
                    val fragments = fragmentManager.fragments
                    val appPreferences = getSharedPreferences("APP_OBJECT_PREFS", MODE_PRIVATE)
                    val prevOrientation =
                        appPreferences.getInt("ORIENTATION", resources.configuration.orientation)
                    var hasPinDialog = false
                    for (fragment in fragments) {
                        hasPinDialog = hasPinDialog || fragment is PINDialogFragment
                    }
                    val orientationChanged = resources.configuration.orientation != prevOrientation
                    appPreferences.edit().putInt("ORIENTATION", resources.configuration.orientation)
                        .apply()
                    if (hasPinDialog || preferenceAccessor.lockInBackground || activity.hashCode() == createdActivityHash
                        && !orientationChanged
                    ) {
                        CoroutineScope(Dispatchers.Main).launch {
                            PINDialogFragment.askPin(
                                pin,
                                false,
                                preferenceAccessor.useBiometric,
                                fragmentManager
                            )
                                .filter { it }
                                .collect { createRateAppReminder(activity) }
                        }
                    }
                }
            } else {
                runReviewCheck = true
            }
        }
        if (mTransactionsWatcherService == null) {
            mTransactionsWatcherService =
                TransactionsWatcherService(mDatabase, appPreferenceAccessor, dashboardTotalsStorage)
        }
        if (sharedDataService == null) {
            sharedDataService = SharedDataService(this, mDatabase, mWrapper)
        } else if (activitiesRunning == 0) {
            sharedDataService?.restart()
        }
        if (runReviewCheck) {
            createRateAppReminder(activity)
        }
        ++activitiesRunning
        createdActivityHash = 0
    }

    override fun onActivityResumed(activity: Activity) {
        mActivity = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
    }

    override fun onActivityPreStopped(activity: Activity) {
        super.onActivityPreStopped(activity)

        --activitiesRunning
        //        if (activitiesRunning == 0) {
//            // app went to background
//        }
        if (mActivity?.get() == activity) {
            mActivity?.clear()
        }
        if (activitiesRunning == 0)
            sharedDataService?.stop()
    }

    override fun onActivityStopped(activity: Activity) {
    }

    override fun onActivitySaveInstanceState(activity: Activity, bundle: Bundle) {}

    override fun onActivityPreDestroyed(activity: Activity) {
        super.onActivityPreDestroyed(activity)

        if (activity.isTaskRoot) {
            mActivity?.clear()
        }
    }

    override fun onActivityDestroyed(activity: Activity) {
    }

    //            @Override
    //            public Iterable<ErrorAttachmentLog> getErrorAttachments(ErrorReport report) {
    //
    ////                /* Attach some text. */
    //                ErrorAttachmentLog textLog = ErrorAttachmentLog.attachmentWithText("This is a text attachment.", "text.txt");
    ////
    ////                /* Attach app icon to test binary. */
    //                Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
    //                ByteArrayOutputStream stream = new ByteArrayOutputStream();
    //                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
    //                byte[] bitMapData = stream.toByteArray();
    //                ErrorAttachmentLog binaryLog = ErrorAttachmentLog.attachmentWithBinary(bitMapData, "icon.jpeg", "image/jpeg");
    //
    //                /* Return attachments as list. */
    //                return Arrays.asList(textLog, binaryLog);
    //            }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (key == PreferencesHelper.SYNC_ENABLED || key == PreferencesHelper.AUTO_SYNC) {
            if (sharedPreferences.getBoolean(
                    PreferencesHelper.SYNC_ENABLED,
                    false
                ) && sharedPreferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
            ) {
                unsubscribe()
                subscribe()
            } else {
                unsubscribe(false)
            }
        }
    }

    private fun createCrashesListener(): AbstractCrashesListener =
        object : AbstractCrashesListener() {
            override fun shouldAwaitUserConfirmation(): Boolean {
                if (activity == null) return true

                AlertDialog.Builder(activity!!)
                    .setTitle(R.string.crash_confirmation_dialog_title)
                    .setMessage(R.string.crash_confirmation_dialog_message)
                    .setPositiveButton(R.string.crash_confirmation_dialog_send_button) { _: DialogInterface?, _: Int ->
                        preferenceAccessor.autoSendCrashReports = false
                        preferenceAccessor.crashReports = true
                    }
                    .setNegativeButton(R.string.crash_confirmation_dialog_not_send_button) { _: DialogInterface?, _: Int ->
                        preferenceAccessor.crashReports = false
                    }
                    .setNeutralButton(R.string.crash_confirmation_dialog_always_send_button) { _: DialogInterface?, _: Int ->
                        preferenceAccessor.autoSendCrashReports = true
                    }
                    .create().show()

                return true
            }

            override fun onBeforeSending(report: ErrorReport) {
                activity?.let {
                    Toast.makeText(it, R.string.crash_before_sending, Toast.LENGTH_SHORT)
                        .show()
                }
            }

            override fun onSendingFailed(report: ErrorReport, e: Exception) {
                activity?.let {
                    Toast.makeText(it, R.string.crash_sent_failed, Toast.LENGTH_SHORT)
                        .show()
                }
            }

            override fun onSendingSucceeded(report: ErrorReport) {
                activity?.let {
                    Toast.makeText(
                        it,
                        getString(R.string.crash_sent_succeeded, report.id),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    private fun createRateAppReminder(activity: Activity) {
        AppRate(activity)
            .setInstallDays(3) // default 10, 0 means install day.
            .setLaunchTimes(10) // default 10
            .setRemindInterval(2) // default 1
            .apply {  // default false
                monitor()

                // Show a dialog if meets conditions
                showRateDialogIfMeetsConditions(activity)
            }
    }

    @OptIn(FlowPreview::class)
    private fun subscribe() {
        if (preferenceAccessor.autoSyncEnabled)
            job4Sync = CoroutineScope(Dispatchers.IO).launch {
                mSyncFlow
                    .debounce(10.seconds)
                    .collect { onTransactionNotification() }
            }
        job4Changes = CoroutineScope(Dispatchers.IO).launch {
            transactionChangeFlow
                .debounce(1.seconds)
                .collect { onAccountUpdated() }
        }

        mEventsReceiver
            .subscribe<TransactionNotificationPair> {
                mSyncFlow.emit(Date().time)
                val oldSize = changedAccounts.size
                if (it.first?.Transaction?.Amount != it.second?.Transaction?.Amount) {
                    it.first?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.OtherTransaction?.Amount != it.second?.OtherTransaction?.Amount) {
                    it.first?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.Transaction?.Account?.id != it.second?.Transaction?.Account?.id) {
                    it.first?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.OtherTransaction?.Account?.id != it.second?.OtherTransaction?.Account?.id) {
                    it.first?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (oldSize != changedAccounts.size) {
                    Log.d("app", "pushing transactionChangeFlow")
                    transactionChangeFlow.emit(Date().time)
                }
            }
        mEventsReceiver
            .subscribe<DataChangeNotification> {
                mDatabase.notifyTableChange(it.dataTable)
                mSyncFlow.emit(Date().time)
                if (it.dataTable == "AccountWithCurrency") {
                    val data = it.model as AccountWithCurrency
                    this.updateAccountWidget(data.account, data.currency)
                }
            }
        mEventsReceiver
            .subscribe<SyncNotification> {
                mDatabase.notifyTableChange(it.tableName)
            }

//        mEventsReceiver
//            .subscribe<UpdateAllWidgetsNotification> {
//                //Report widgets
//                val ids = AppWidgetManager.getInstance(this)
//                    .getAppWidgetIds(ComponentName(this, ReportWidget::class.java))
//                for (id in ids) {
//                    ReportWidgetConfigureActivity.launchReportUpdater(this, id)
//                }
//            }
    }

    private fun unsubscribe(fullUnsubscribe: Boolean = true) {
        job4Sync?.cancel()
        job4Sync = null
        if (fullUnsubscribe) {
            job4Changes?.cancel()
            job4Changes = null
            mEventsReceiver.unsubscribe()
        }
    }

    private fun onTransactionNotification() {
        if (preferenceAccessor.syncEnabled && preferenceAccessor.autoSyncEnabled) {
            // Do not keep sync notification
            SynchronizationWorker.launchOnce(
                this,
                forceHideNotification = true,
                autoLaunch = true,
                wifiOnly = preferenceAccessor.autoSyncWifiOnly
            )
        }
    }

    private fun onAccountUpdated() {
        Log.d("app", "onAccountUpdated $changedAccounts")
        val tempSet = changedAccounts.toSet()
        changedAccounts.clear()
        CoroutineScope(Dispatchers.IO).launch {
            val accounts = mDatabase.accountRepo.allWithCurrency.first()
                .filter { tempSet.contains(it.account.id) }
            this@App.applicationContext.updateAccountWidgets(accounts)
        }
        //AccountBalance widgets
        AccountsListUpdateWorker.launchOnce(this)
    }

    private fun triggerWidgetsOnAppUpdate(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val key = "APP_VERSION_TO_CHECK"
        val latestVersion = preferences.getString(key, "")
        if (latestVersion != BuildConfig.VERSION_NAME) {
            WidgetHelper.updateAllWidgets(context, true)
            preferences.edit()
                .putString(key, BuildConfig.VERSION_NAME)
                .apply()
        }
    }
}
