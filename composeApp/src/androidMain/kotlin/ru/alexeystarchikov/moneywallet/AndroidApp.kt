package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.os.Bundle
import android.util.Log
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.AbstractCrashesListener
import com.microsoft.appcenter.crashes.Crashes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.core.extension.coroutinesEngine
import org.koin.core.runOnKoinStarted
import org.koin.core.waitAllStartJobs
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAccountWidget
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAccountWidgets
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAllAccountWidgets
import ru.alexeystarchikov.moneywallet.accounts.di.accountsModule
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.di.calendarModule
import ru.alexeystarchikov.moneywallet.di.cloudBackupModule
import ru.alexeystarchikov.moneywallet.di.databaseModule
import ru.alexeystarchikov.moneywallet.di.internalInfrastructureModule
import ru.alexeystarchikov.moneywallet.di.mobileServicesModule
import ru.alexeystarchikov.moneywallet.di.networkModule
import ru.alexeystarchikov.moneywallet.di.synchronizationModule
import ru.alexeystarchikov.moneywallet.di.transactionProcessingModule
import ru.alexeystarchikov.moneywallet.di.viewModelScopedModule
import ru.alexeystarchikov.moneywallet.di.viewModelsModule
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.MapsHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.StoreHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.di.appRateModule
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.di.shortcutsPreferencesModule
import ru.alexeystarchikov.moneywallet.preferences.synchronization.di.syncDiModule
import ru.alexeystarchikov.moneywallet.preferences.transactions.di.transactionsModule
import ru.alexeystarchikov.moneywallet.reports.di.reportsModule
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.transaction_edit.di.transactionEditModule
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker
import java.lang.ref.WeakReference
import java.util.Date
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class AndroidApp : Application(), KoinComponent, ActivityLifecycleCallbacks {

    private var mActivity: WeakReference<Activity?>? = null
    private var mTransactionsWatcherService: TransactionsWatcherService? = null
    private var activitiesRunning = 0
    private val mSyncFlow = MutableSharedFlow<Long>()
    private val transactionChangeFlow = MutableSharedFlow<Long>()
    private val changedAccounts = mutableSetOf<Uuid>()
    private var job4Sync: Job? = null
    private var job4Changes: Job? = null
    private val mEventsReceiver = EventsReceiver()

    private val mDatabase: MoneyWalletDatabase by inject()

    private val analyticsPreferenceAccessor: AnalyticsPreferenceAccessor by inject()
    private val appPreferenceAccessor: ApplicationPreferenceAccessor by inject()
    private val trnPreferenceAccessor: TransactionPreferenceAccessor by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()

    private val dashboardTotalsStorage: DashboardTotalsStorage by inject()
    private val appTracerConfigurator: AppTracerConfigurator by inject()

    private var autoSyncWifiOnly = false

//    override fun onKoinStartup(): KoinAppDeclaration = {
//        androidContext(this@App)
//        modules(sharedModule, platformModule)
//    }

    override fun onCreate() {
        super.onCreate()

        startKoin {
            // Log Koin into Android logger
            androidLogger()
            // Reference Android context
            androidContext(this@AndroidApp)
            coroutinesEngine(Dispatchers.IO)

            workManagerFactory()
            modules(
                viewModelsModule,
                internalInfrastructureModule,
                mobileServicesModule,
                synchronizationModule,
                transactionProcessingModule,
                databaseModule,
                cloudBackupModule,
                calendarModule,
                viewModelScopedModule,
                accountsModule,
                appRateModule,
                shortcutsPreferencesModule,
                syncDiModule,
                transactionsModule,
                reportsModule,
                transactionEditModule,
                networkModule
            )
        }
        val koin = KoinPlatform.getKoin()
        koin.runOnKoinStarted {
            val applicationPreferenceAccessor = koin.get<ApplicationPreferenceAccessor>()
            val database = koin.get<MoneyWalletDatabase>()
            val customReportStorageProvider = koin.get<CustomReportStorageProvider>()
            val dashboardStorage = koin.get<DashboardTotalsStorage>()

            val readyToRestore = applicationPreferenceAccessor.isReadyToRestore()
            if (readyToRestore) {
                database.recreate(this)
                try {
                    val preferencesToRestore = getKoin().getAll<PreferenceBackupRestore>()
                    PreferencesHelper.restoreValues(
                        customReportStorageProvider,
                        database.optionDao.all,
                        database.openHelper.writableDatabase,
                        preferencesToRestore,
                        dashboardStorage
                    )
                } catch (exception: java.lang.IllegalStateException) {
                    CrashesHelper.logError(exception, "MainActivity.isReadyToRestore")
                    DatabaseHelper.DbHelper(this, "moneywallet.sqlite", null, DB_VERSION)
                        .use { helper ->
                            helper.writableDatabase.use { databaseHelper ->
                                databaseHelper.execSQL("pragma user_version=0")
                            }
                        }
                    triggerRebirth(this, MainActivity::class.java)
                }
                WidgetHelper.updateAllWidgets(this, true)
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
            BuildConfig.AppCenterSecret,
            Analytics::class.java,
            Crashes::class.java
        )

        runBlocking {
            val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
            val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
            appTracerConfigurator.init(this@AndroidApp, crashReports, analyticReports)
        }

        StoreHelper.configure(this)

        registerActivityLifecycleCallbacks(this)

        CoroutineScope(Dispatchers.IO).launch {
            getKoin().get<LicenseService>().init(this@AndroidApp)
        }

        subscribe()

        CoroutineScope(Dispatchers.IO).launch {
            appPreferenceAccessor.version.collect { latestVersion ->
                if (latestVersion != BuildConfig.VERSION_NAME) {
                    WidgetHelper.updateAllWidgets(this@AndroidApp, true)
                    appPreferenceAccessor.setVersion(BuildConfig.VERSION_NAME)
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
                TransactionsWatcherService(mDatabase, appPreferenceAccessor, dashboardTotalsStorage)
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

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun subscribe() {
        job4Sync = CoroutineScope(Dispatchers.IO).launch {
            combine(
                syncPreferenceAccessor.autoSyncEnabledFlow,
                syncPreferenceAccessor.syncEnabledFlow
            ) { p1, p2 -> p1 && p2 }
                .filter { it }
                .flatMapLatest { mSyncFlow.debounce(10.seconds) }
                .collect { onTransactionNotification() }
        }
        CoroutineScope(Dispatchers.IO).launch {
            syncPreferenceAccessor.autoSyncWifiOnlyFlow.collect { autoSyncWifiOnly = it }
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
                if (it.dataTable == "Account") {
                    val account = it.model as Account
                    if (account.id.isEmpty() && account.currencyId.isEmpty()) {
                        this.updateAllAccountWidgets()
                    } else {
                        mDatabase.currencyRepo.observeAll
                            .map { x -> x.firstOrNull { c -> c.id == account.currencyId } }
                            .flatMapLatest { trnPreferenceAccessor.preserveDecimalsFlow.map { x -> it to x } }
                            .map { x ->
                                x.first?.setPreserveDecimals(x.second)
                                x.first
                            }
                            .take(1)
                            .filterNotNull()
                            .collect { currency -> updateAccountWidget(account, currency) }
                    }
                } else if (it.dataTable == "Transaction") {
                    TransactionsWidgetUpdateWorker.launchOnce(this)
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
        // Do not keep sync notification
        SynchronizationWorker.launchOnce(
            this,
            forceHideNotification = true,
            autoLaunch = true,
            wifiOnly = autoSyncWifiOnly
        )
    }

    private fun onAccountUpdated() {
        Log.d("app", "onAccountUpdated $changedAccounts")
        val tempSet = changedAccounts.toSet()
        changedAccounts.clear()
        CoroutineScope(Dispatchers.IO).launch {
            val accounts = mDatabase.accountRepo.allWithBalance.first()
                .filter { tempSet.contains(it.id) }
            val currencies = combine(
                mDatabase.currencyRepo.observeAll,
                trnPreferenceAccessor.preserveDecimalsFlow
            ) { list, preserveDecimals ->
                list
                    .onEach { it.setPreserveDecimals(preserveDecimals) }
                    .associateBy { it.id }
            }.first()
            this@AndroidApp.applicationContext.updateAccountWidgets(accounts, currencies)
        }
        //AccountBalance widgets
        AccountsListUpdateWorker.launchOnce(this)
    }
}
