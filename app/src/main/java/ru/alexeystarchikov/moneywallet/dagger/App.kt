package ru.alexeystarchikov.moneywallet.dagger

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.content.Context
import android.content.DialogInterface
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import androidx.preference.PreferenceManager
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.AbstractCrashesListener
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.model.ErrorReport
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dagger.components.AppComponent
import ru.alexeystarchikov.moneywallet.dagger.components.DaggerAppComponent
import ru.alexeystarchikov.moneywallet.dialogs.PINDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.PINDialogFragment.Companion.askPin
import ru.alexeystarchikov.moneywallet.Encryption.decrypt
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.appRate.AppRate
import ru.alexeystarchikov.moneywallet.dagger.modules.*
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.notifications.initNotifications
import ru.alexeystarchikov.moneywallet.services.SharedDataService
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class App : Application(), ActivityLifecycleCallbacks,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private var _appComponent: AppComponent? = null
    val appComponent get() = _appComponent!!

    private var mActivity: WeakReference<Activity?>? = null
    private var mTransactionsWatcherService: TransactionsWatcherService? = null
    private var sharedDataService: SharedDataService? = null
    private var restart = false
    private var activitiesRunning = 0
    private var transactionsTrackingSubscription: Disposable? = null

    @Inject
    lateinit var licenseService: LicenseService

    @Inject
    lateinit var eventBus: EventBus

    override fun onCreate() {
        super.onCreate()

        // AppCenter
        Crashes.setListener(crashesListener)
        AppCenter.start(
            this,
            BuildConfig.AppCenterSecret,
            Analytics::class.java,
            Crashes::class.java
        )
        // Configuring crashes and analytics
        PreferencesHelper.configureAnalytics(this)
        val msm = MobileServicesModule()
        val sm = SynchronizationModule()
        _appComponent = DaggerAppComponent.builder()
            .appModule(AppModule(this))
            .databaseModule(DatabaseModule())
            .internalInfrastructureModule(InternalInfrastructureModule())
            .mobileServicesModule(msm)
            .synchronizationModule(sm)
            .build()
        registerActivityLifecycleCallbacks(this)
        RxJavaPlugins.setErrorHandler { logError(it, "setErrorHandler") }

        _appComponent?.inject(this)
        CoroutineScope(Dispatchers.IO).launch {
            licenseService.init(this@App)
        }

        // Initializing notifications
        initNotifications()

        PreferenceManager.getDefaultSharedPreferences(this)?.let { preferences ->
            preferences.registerOnSharedPreferenceChangeListener(this)
            if (preferences.getBoolean(PreferencesHelper.SYNC_ENABLED, false))
                subscribeToTransactions()
        }

        triggerWidgetsOnAppUpdate(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        _appComponent = null
        sharedDataService?.destroy()
        sharedDataService = null
        mTransactionsWatcherService?.destroy()
        mTransactionsWatcherService = null
        unregisterActivityLifecycleCallbacks(this)
        transactionsTrackingSubscription?.dispose()
    }

    val activity: Activity?
        get() = mActivity?.get()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        restart = mActivity?.get() == null
        mActivity = WeakReference(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        var runReviewCheck = false
        if (activitiesRunning == 0) {
            // app went from background
            val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
            if (preferences.getBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)) {
                val pin = decrypt(preferences.getString(PreferencesHelper.PASSWORD_PIN_VALUE, ""))
                if (pin.isBlank()) {
                    preferences.edit()
                        .putBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)
                        .remove(PreferencesHelper.PASSWORD_PIN_VALUE)
                        .apply()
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
                    if (fragments.isEmpty() || hasPinDialog || preferences.getBoolean(
                            PreferencesHelper.LOCK_IN_BACKGROUND,
                            true
                        ) && !orientationChanged
                    ) {
                        askPin(
                            pin,
                            false,
                            preferences.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false),
                            fragmentManager
                        )
                            .doOnSuccess { if (it) createRateAppReminder(activity) }
                            .subscribe()
                    }
                }
            } else {
                runReviewCheck = true
            }
        }
        ++activitiesRunning
        if (mTransactionsWatcherService == null) {
            mTransactionsWatcherService = TransactionsWatcherService(this)
        }
        if (sharedDataService == null) {
            sharedDataService = SharedDataService(this)
        } else if (restart) {
            sharedDataService?.restart()
        }
        restart = false
        if (runReviewCheck) {
            createRateAppReminder(activity)
        }
    }

    override fun onActivityResumed(activity: Activity) {
        mActivity = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivityStopped(activity: Activity) {
        --activitiesRunning
        //        if (activitiesRunning == 0) {
//            // app went to background
//        }
        if (mActivity?.get() == activity) {
            mActivity?.clear()
        }
    }

    override fun onActivitySaveInstanceState(activity: Activity, bundle: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {
        if (activity.isTaskRoot) {
            mActivity?.clear()
        }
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

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key == PreferencesHelper.SYNC_ENABLED || key == PreferencesHelper.AUTO_SYNC) {
            if (sharedPreferences.getBoolean(
                    PreferencesHelper.SYNC_ENABLED,
                    false
                ) && sharedPreferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
            ) {
                subscribeToTransactions()
            } else {
                transactionsTrackingSubscription?.dispose()
                transactionsTrackingSubscription = null
            }
        }
    }

    private val crashesListener: AbstractCrashesListener
        get() = object : AbstractCrashesListener() {
            override fun shouldAwaitUserConfirmation(): Boolean {
                if (activity == null) return true
                val builder = AlertDialog.Builder(activity!!)
                builder
                    .setTitle(R.string.crash_confirmation_dialog_title)
                    .setMessage(R.string.crash_confirmation_dialog_message)
                    .setPositiveButton(R.string.crash_confirmation_dialog_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(this@App).edit()
                            .putBoolean("crash_reports_auto_send", false).apply()
                        Crashes.notifyUserConfirmation(Crashes.SEND)
                    }
                    .setNegativeButton(R.string.crash_confirmation_dialog_not_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(this@App).edit()
                            .putBoolean("crash_reports_auto_send", false).apply()
                        Crashes.notifyUserConfirmation(Crashes.DONT_SEND)
                    }
                    .setNeutralButton(R.string.crash_confirmation_dialog_always_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(this@App).edit()
                            .putBoolean("crash_reports_auto_send", true).apply()
                        Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
                    }
                builder.create().show()
                return true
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
            override fun onBeforeSending(report: ErrorReport) {
                if (activity != null) {
                    Toast.makeText(activity, R.string.crash_before_sending, Toast.LENGTH_SHORT)
                        .show()
                }
            }

            override fun onSendingFailed(report: ErrorReport, e: Exception) {
                if (activity != null) {
                    Toast.makeText(activity, R.string.crash_sent_failed, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onSendingSucceeded(report: ErrorReport) {
                if (activity != null) {
//                    val message = "${getString(R.string.crash_sent_succeeded)}\r\nCrash ID: ${report.id}\r\n${report.stackTrace}"
                    val message =
                        "${getString(R.string.crash_sent_succeeded)}\r\nCrash ID: ${report.id}"
                    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
                }
            }
        }

    private fun createRateAppReminder(activity: Activity) {
        AppRate(activity)
            .setInstallDays(3) // default 10, 0 means install day.
            .setLaunchTimes(10) // default 10
            .setRemindInterval(2) // default 1
            .setDebug(false).apply {  // default false
                monitor()

                // Show a dialog if meets conditions
                showRateDialogIfMeetsConditions(activity)
            }
    }

    private fun subscribeToTransactions() {
        transactionsTrackingSubscription =
            eventBus.queue(EventQueue.TRANSACTION_NOTIFICATION_EVENT)
                .debounce(10, TimeUnit.SECONDS)
                .doOnNext { onTransactionNotification() }
                .subscribe()
    }

    private fun onTransactionNotification() {
        PreferenceManager.getDefaultSharedPreferences(this)?.let { preferences ->
            if (preferences.getBoolean(
                    PreferencesHelper.SYNC_ENABLED,
                    false
                ) && preferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
            )
            // Do not keep sync notification
                SynchronizationWorker.launchOnce(this, forceHideNotification = true)
        }
    }

    private fun triggerWidgetsOnAppUpdate(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val key = "APP_VERSION_TO_CHECK"
        val latestVersion = preferences.getString(key, "")
        if (latestVersion != BuildConfig.VERSION_NAME) {
            WidgetHelper.updateAllWidgets(context)
            preferences.edit()
                .putString(key, BuildConfig.VERSION_NAME)
                .apply()
        }
    }
}
