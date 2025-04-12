package ru.alexeystarchikov.moneywallet.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.koin.androidx.workmanager.dsl.worker
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.AppStoreCheck
import ru.alexeystarchikov.moneywallet.StoreCheck
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.InterestRateSetupViewModel
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.accounts_list_widget.application.AccountsListWidgetViewModel
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.application.AndroidAppAnalytics
import ru.alexeystarchikov.moneywallet.application.AndroidAppServices
import ru.alexeystarchikov.moneywallet.application.AndroidAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.AndroidBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.AndroidBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.AndroidCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.AndroidDataStoreFactory
import ru.alexeystarchikov.moneywallet.application.AndroidFileManager
import ru.alexeystarchikov.moneywallet.application.AndroidShortcutsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidWidgetHelper
import ru.alexeystarchikov.moneywallet.application.AppReviewLauncherImpl
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.application.CategoryUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.application.DatabasePreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.application.ScheduleOverdueCalculatorImpl
import ru.alexeystarchikov.moneywallet.biometrics.AndroidBiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCasesImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactoryImpl
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.dao.AndroidMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getWorkDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.data.repository.CurrencyInfoRepositoryImpl
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.AndroidScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountDetailsUseCaseFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.application.AndroidSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.PinAskViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.preferences.analytics.application.AnalyticsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.app.application.ApplicationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.application.ConfirmationsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.ExportToDataViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationLogViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.widget.ReportUpdateWorker
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.LicenseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.PurchaseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.SyncServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrencyTransferViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrentLocationViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

actual val platformModule = module {
    factoryOf(::AndroidAppServices).bind<AppServices>()
    factoryOf(::AndroidFileManager).bind<FileManager>()
    factoryOf(::AndroidDataStoreFactory).bind<DataStoreFactory>()
    factoryOf(::AndroidBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
    factoryOf(::AndroidMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::AndroidAppAnalytics).bind<AppAnalytics>()
    singleOf(::AndroidSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    singleOf(::AndroidCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::AndroidShortcutsProvider).bind<ShortcutsProvider>()
    factoryOf(::AndroidScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
}

val androidInternalInfrastructureModule = module {
    single<AuthLayerWrapper>(named("OneDrive")) {
        MSALWrapperImpl(
            name = "OneDriveMSALWrapper",
            scopes = arrayOf("files.readwrite"),
            timeService = get(),
            context = get()
        )
    }
    factoryOf(::CurrencyInfoRepositoryImpl).bind<CurrencyInfoRepository>()
    factoryOf(::StoreCheck).bind<AppStoreCheck>()
    singleOf(::AndroidAppTracerConfigurator).bind<AppTracerConfigurator>()
    singleOf(::AndroidWidgetHelper).bind<WidgetHelper>()
    factoryOf(::AndroidBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
}

val mobileServicesModule = module {
    single {
        LocationObserverImpl(
            get(),
            true
        )
    }.bind<ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver>()
    single {
        LocationObserverImpl(
            get(),
            true
        )
    }.bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
    singleOf(::ApplicationUpdateChecker).bind<AppUpdateCheck>()
}

@OptIn(ExperimentalSerializationApi::class)
val synchronizationModule = module {
    singleOf(::PurchaseServiceImpl).bind<PurchaseService>()
    single<LicenseService> {
        LicenseServiceImpl(
            authWrapper = get(named("GenericSync")),
            purchaseService = get(),
            preferenceAccessor = get(),
            context = get()
        )
    }
    singleOf(::SyncServiceImpl).bind<SyncService>()
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            get(),
            MSALWrapperImpl(
                name = "SyncMSALWrapper",
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                timeService = get(),
                context = get()
            ),
            YALWrapperImpl(
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                jwtResult = true,
                context = get(),
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
        )
    }
    worker {
        SynchronizationWorker(
            get(),
            get(),
            get(),
            get(named("GenericSync")),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }
}

actual val databaseModule = module {
    single {
        MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder(get(), "moneywallet.sqlite")
            )
        )
    }.bind<MoneyWalletDatabase>().bind<IMoneyWalletDatabase>()
    single {
        WorkDatabase.createInstance(getWorkDatabaseBuilder(get(), "work.sqlite"))
    }.bind<WorkDatabase>().bind<IWorkDatabase>()
}

val cloudBackupModule = module {
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        GenericCloudStorageALWrapperImpl(
            get(),
            MSALWrapperImpl(
                name = "OneDriveStorageALWrapper",
                scopes = arrayOf("files.readwrite"),
                timeService = get(),
                context = get()
            ),
            YALWrapperImpl(
                scopes = emptyArray(),
                jwtResult = false,
                context = get(),
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
        )
    }
    singleOf(::CloudStorageFactoryImpl).bind<CloudStorageFactory>()
    singleOf(::DatabasePreferenceAccessorImpl)
        .bind<DatabasePreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    factoryOf(::AndroidBackupBackgroundJob).bind<BackupBackgroundJob>()
    worker {
        BackupWorker(
            get(),
            get(),
            get(named("GenericCloudStorageAuthenticator")),
            get(),
            get(),
            getAll(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }
}

val calendarModule = module {
    factoryOf(::CalendarUseCasesImpl).bind<CalendarUseCases>()
}

val viewModelScopedModule = module {
    singleOf(::AccountDetailsUseCaseFactoryImpl).bind<AccountDetailsUseCaseFactory>()
    singleOf(::AccountUiModelFactoryImpl).bind<AccountUiModelFactory>()
    singleOf(::CategoryUiModelFactoryImpl).bind<CategoryUiModelFactory>()
    singleOf(::AndroidSystemContactsProvider).bind<SystemContactsProvider>()
    singleOf(::ScheduleOverdueCalculatorImpl).bind<ScheduleOverdueCalculator>()
}

@OptIn(ExperimentalCoroutinesApi::class)
val viewModelsModule = module {
    viewModel { MainViewModel(get(), get(), get(), get(named("GenericSync")), get(), get()) }
    viewModelOf(::ScanQrCodeViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::ScheduledTransactionsViewModel)
    viewModelOf(::ScheduledTransactionHistoryViewModel)
    workerOf(::ScheduledTransactionsWorker)
    viewModelOf(::ReceiversViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::ProjectsViewModel)
    viewModelOf(::TagsViewModel)
    viewModelOf(::PinAskViewModel)
    viewModelOf(::MapViewModel)
    viewModelOf(::AmountViewModel)
    viewModelOf(::AccountGroupEditViewModel)
    viewModelOf(::AppAboutViewModel)
    // Accounts
    viewModelOf(::AccountListViewModel)
    viewModelOf(::AccountGroupListViewModel)
    viewModelOf(::AccountsListWidgetViewModel)
    viewModelOf(::AccountProjectionViewModel)
    viewModelOf(::AccountDetailsViewModel)
    viewModelOf(::CategorySelectViewModel)
    viewModelOf(::AccountEditViewModel)
    viewModelOf(::InterestRateSetupViewModel)
    workerOf(::AccountsListUpdateWorker)

    viewModelOf(::CalendarViewModel)

    viewModelOf(::CurrencyListViewModel)
    viewModelOf(::CurrencyViewModel)
    // Transaction edit
    viewModelOf(::TransactionEditViewModel)
    viewModelOf(::SplitEditViewModel)
    viewModelOf(::ScheduledTransactionEditViewModel)

    viewModelOf(::CurrencyTransferViewModel)
    viewModelOf(::CurrentLocationViewModel)
    // Preferences
    viewModelOf(::PreferencesViewModel)
    viewModel {
        SynchronizationPreferencesViewModel(
            appPreferenceAccessor = get(),
            syncPreferenceAccessor = get(),
            workDb = get(),
            authWrapper = get(named("GenericSync")),
            licenseService = get(),
            syncStatusProvider = get(),
            appServices = get(),
            platform = get()
        )
    }
    viewModelOf(::SecurityPreferencesViewModel)
    viewModelOf(::ShortcutsViewModel)
    viewModelOf(::ShortcutEditViewModel)
    viewModelOf(::SynchronizationLogViewModel)
    viewModelOf(::ExportToDataViewModel)
    viewModelOf(::ApplicationPreferencesViewModel)
    viewModelOf(::CsvImportViewModel)
    viewModelOf(::ConfirmationsPreferencesViewModel)
    viewModelOf(::AnalyticsPreferencesViewModel)
    viewModelOf(::TransactionsPreferencesViewModel)
    viewModel {
        DatabasePreferencesViewModel(
            get(),
            get(),
            get(),
            get(named("GenericCloudStorageAuthenticator")),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }
    workerOf(::DatabaseMaintenanceWorker)

    viewModelOf(::LoanCalculatorViewModel)
    // Reports
    viewModelOf(::ReportsViewModel)
    viewModelOf(::ReportDetailsViewModel)
    viewModelOf(::ReportSettingsViewModel)
    workerOf(::ReportUpdateWorker)
    // Budgets
    viewModelOf(::BudgetsViewModel)
    viewModelOf(::BudgetDetailsViewModel)
    viewModelOf(::BudgetEditViewModel)
    // Transactions list
    viewModelOf(::TransactionsListViewModel)
    workerOf(::TransactionsWidgetUpdateWorker)
}

@OptIn(ExperimentalSerializationApi::class)
val networkModule = module {
    single<Json> {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            allowStructuredMapKeys = true
            coerceInputValues = true
            useArrayPolymorphism = true
            prettyPrint = true
            encodeDefaults = true
            allowTrailingComma = true
        }
    }

    single<HttpClient> {
        HttpClient(OkHttp.create()) {
            install(ContentNegotiation) {
                json(get<Json>())
            }
            install(Logging) {
                logger = Logger.ANDROID
                level = LogLevel.ALL
                filter {
                    it.headers[HttpHeaders.ContentType] != ContentType.Application.OctetStream.toString() &&
                            (it.body as? OutgoingContent.ByteArrayContent)?.contentType != ContentType.Application.OctetStream
                }
            }
        }
    }
}