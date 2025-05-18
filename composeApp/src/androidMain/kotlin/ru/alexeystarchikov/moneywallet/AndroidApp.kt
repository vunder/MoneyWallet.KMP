package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.os.Bundle
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.AbstractCrashesListener
import com.microsoft.appcenter.crashes.Crashes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.extension.coroutinesEngine
import org.koin.core.runOnKoinStarted
import org.koin.core.waitAllStartJobs
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.di.androidInternalInfrastructureModule
import ru.alexeystarchikov.moneywallet.di.initKoin
import ru.alexeystarchikov.moneywallet.di.mobileServicesModule
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.MapsHelper
import ru.alexeystarchikov.moneywallet.helpers.StoreHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.di.appRateModule
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import java.lang.ref.WeakReference

class AndroidApp : Application(), KoinComponent, ActivityLifecycleCallbacks {
    private var mActivity: WeakReference<Activity?>? = null
    private var mTransactionsWatcherService: TransactionsWatcherService? = null
    private var activitiesRunning = 0

    private val mDatabase: MoneyWalletDatabase by inject()

    private val analyticsPreferenceAccessor: AnalyticsPreferenceAccessor by inject()
    private val appPreferenceAccessor: ApplicationPreferenceAccessor by inject()
    private val trnPreferenceAccessor: TransactionPreferenceAccessor by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()
    private val syncStatusProvider: SynchronizationStatusProvider by inject()

    private val dashboardTotalsStorage: DashboardTotalsStorage by inject()
    private val appTracerConfigurator: AppTracerConfigurator by inject()

    private val widgetHelper: WidgetHelper by inject()


//    override fun onKoinStartup(): KoinAppDeclaration = {
//        androidContext(this@App)
//        modules(sharedModule, platformModule)
//    }

    override fun onCreate() {
        super.onCreate()

        initKoin {
            // Log Koin into Android logger
//            androidLogger()
            // Reference Android context
            androidContext(this@AndroidApp)
            coroutinesEngine(Dispatchers.IO)

            workManagerFactory()
            modules(
                androidInternalInfrastructureModule,
                mobileServicesModule,
                appRateModule
            )
        }
        val koin = KoinPlatform.getKoin()
        koin.runOnKoinStarted {
            val applicationPreferenceAccessor = koin.get<ApplicationPreferenceAccessor>()
//            val database = koin.get<MoneyWalletDatabase>()
//            val customReportStorageProvider = koin.get<CustomReportStorageProvider>()
//            val dashboardStorage = koin.get<DashboardTotalsStorage>()

            val readyToRestore = applicationPreferenceAccessor.isReadyToRestore()
            if (readyToRestore) {
//                database.recreate()
//                try {
//                    val preferencesToRestore = getKoin().getAll<PreferenceBackupRestore>()
//                    PreferencesHelper.restoreValues(
//                        customReportStorageProvider,
//                        database.optionDao.all.first(),
//                        database.idReferenceDao,
//                        preferencesToRestore,
//                        dashboardStorage
//                    )
//                } catch (exception: java.lang.IllegalStateException) {
//                    CrashesHelper.logError(exception, "MainActivity.isReadyToRestore")
//                    val databaseFullPath =
//                        get<FileManager>().getDatabasePath("moneywallet.sqlite").toString()
//                    BundledSQLiteDriver().open(databaseFullPath).use { sqliteConnection ->
//                        sqliteConnection.execSQL("pragma user_version=0")
//                    }
//                    get<AppServices>().triggerRebirth()
//                }
//                widgetHelper.updateAllWidgets(true)
                applicationPreferenceAccessor.restoreDone()
            }
        }

        koin.waitAllStartJobs()
        koin.runOnKoinStarted {
        }

        // AppCenter
        Crashes.setListener(object : AbstractCrashesListener() {
        })
        AppCenter.start(
            this,
            BuildKonfig.AppCenterSecret,
            Analytics::class.java,
            Crashes::class.java
        )

        runBlocking {
            val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
            val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
            appTracerConfigurator.init(crashReports, analyticReports)
        }

        StoreHelper.configure(this)

        registerActivityLifecycleCallbacks(this)

        CoroutineScope(Dispatchers.IO).launch {
            getKoin().get<LicenseService>().init()
        }

        subscribe()

        CoroutineScope(Dispatchers.IO).launch {
            appPreferenceAccessor.version.collect { latestVersion ->
                if (latestVersion != BuildKonfig.VERSION_NAME) {
                    widgetHelper.updateAllWidgets(true)
                    appPreferenceAccessor.setVersion(BuildKonfig.VERSION_NAME)
                }
            }
        }

        MapsHelper.initialize(applicationContext)
    }

    override fun onTerminate() {
        super.onTerminate()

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
            runReviewCheck = true
        }
        if (mTransactionsWatcherService == null) {
            mTransactionsWatcherService =
                TransactionsWatcherService(
                    mDatabase,
                    appPreferenceAccessor,
                    syncPreferenceAccessor,
                    trnPreferenceAccessor,
                    dashboardTotalsStorage,
                    currentPlatform,
                    widgetHelper,
                    syncStatusProvider
                )
        }
        if (runReviewCheck) {
            createRateAppReminder()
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


    private fun createRateAppReminder() {
        CoroutineScope(Dispatchers.IO).launch {
            getKoin().inject<AppRate>().value.monitor()
        }
    }

    private fun subscribe() {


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

    private fun unsubscribe() {
        mTransactionsWatcherService?.destroy()
    }
}
