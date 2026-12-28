package ru.alexeystarchikov.moneywallet.di

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.InterestRateSetupViewModel
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.application.AnalyticsPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ApplicationAppearanceViewModel
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.application.CategoryUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.application.ConfirmationsPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.CryptoImpl
import ru.alexeystarchikov.moneywallet.application.DataExportPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.DataStoreFactoryImpl
import ru.alexeystarchikov.moneywallet.application.DatabasePreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ListDetailExperimentAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.application.ScheduleOverdueCalculatorImpl
import ru.alexeystarchikov.moneywallet.application.SecurityPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.StringResourceProviderImpl
import ru.alexeystarchikov.moneywallet.application.SynchronizationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.TransactionPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCasesImpl
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application.ReceiverHierarchyService
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsAccessorFactory
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.data.TimeServiceImpl
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.Crypto
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.getPlatform
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountDetailsUseCaseFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.PinAskViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsAccessorFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsStorageImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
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
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationLogViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceProcessor
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionProcessor
import ru.alexeystarchikov.moneywallet.services.TempFileSaver
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.LicenseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.ServerLicenseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.SyncServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrencyTransferViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrentLocationViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsUseCasesImpl
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import ru.alexeystarchikov.moneywallet.whatsNew.application.WhatsNewService
import ru.alexeystarchikov.moneywallet.whatsNew.application.WhatsNewViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.whatsNew.data.ReleaseNotesReader

expect val platformModule: Module

@OptIn(ExperimentalSerializationApi::class)
val sharedModule = module {
    viewModelOf(::AppAboutViewModel)
    viewModelOf(::AmountViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::ProjectsViewModel)
    viewModelOf(::TagsViewModel)

    // Internal infrastructure
//    singleOf(::CurrencyInfoRepositoryImpl).bind<CurrencyInfoRepository>()
//    singleOf(::StoreCheck).bind<AppStoreCheck>()
    singleOf(::TimeServiceImpl).bind<TimeService>()
    single {
        TempFileSaver(
            dialog = get(),
            databasePreferences = get(),
            timeService = get(),
            crashLogger = get()
        )
    }
//    singleOf(::AppTracerConfiguratorImpl).bind<AppTracerConfigurator>()
    singleOf(::AnalyticsPreferenceAccessorImpl)
        .bind<AnalyticsPreferenceAccessor>()
    singleOf(::ConfirmationsPreferenceAccessorImpl)
        .bind<ConfirmationsPreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    singleOf(::DataExportPreferenceAccessorImpl)
        .bind<DataExportPreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    singleOf(::ApplicationPreferenceAccessorImpl)
        .bind<ApplicationPreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    singleOf(::SynchronizationPreferenceAccessorImpl).bind<SynchronizationPreferenceAccessor>()
    singleOf(::TransactionPreferenceAccessorImpl)
        .bind<TransactionPreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    singleOf(::DatabasePreferenceAccessorImpl)
        .bind<DatabasePreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
    singleOf(::SecurityPreferenceAccessorImpl).bind<SecurityPreferenceAccessor>()
    single<ListDetailExperimentAccessor> { ListDetailExperimentAccessorImpl(get()) }
    single {
        WhatsNewService(
            preferences = get(),
            reader = ReleaseNotesReader(get()),
            currentVersion = BuildKonfig.ShortVersion,
            hasTransactions = { !get<IMoneyWalletDatabase>().transactionDao.noTransactions() }
        )
    }
    viewModelOf(::WhatsNewViewModel)
    viewModelOf(::StartupDialogs)
    singleOf(::DashboardTotalsAccessorFactoryImpl).bind<DashboardTotalsAccessorFactory>()
    singleOf(::DashboardTotalsStorageImpl).bind<DashboardTotalsStorage>()
//    singleOf(::WidgetHelperImpl).bind<WidgetHelper>()
//    singleOf(::BackgroundWorkerHelperImpl).bind<BackgroundWorkerHelper>()
    singleOf(::StringResourceProviderImpl).bind<StringResourceProvider>()
    factory<Platform> { getPlatform() }
    factoryOf(::CryptoImpl).bind<Crypto>()
    factoryOf(::DataStoreFactoryImpl).bind<DataStoreFactory>()
    singleOf(::ServerLicenseServiceImpl).bind<ServerLicenseService>()
    singleOf(::SyncServiceImpl).bind<SyncService>()
    single<LicenseService> {
        LicenseServiceImpl(
            authWrapper = get(named("GenericSync")),
            purchaseService = get(),
            preferenceAccessor = get(),
            dataStoreFactory = get(),
            timeService = get(),
            connectivity = get(),
            paymentService = get(),
            crashLogger = get()
        )
    }
    factoryOf(::ReceiverHierarchyService)
    factoryOf(::ScheduledTransactionProcessor)
    factoryOf(::DatabaseMaintenanceProcessor)
}

val transactionProcessingModule = module {
    factoryOf(::MemoProcessorImpl).bind<MemoProcessor>()
    factoryOf(::TransactionsUseCasesImpl).bind<TransactionsUseCasesFactory>()
}

expect val databaseModule: Module

val viewModelsModule = module {
    viewModel {
        MainViewModel(
            get(),
            get(),
            get(named("GenericSync")),
            get(),
            get()
        )
    }
    viewModelOf(::ScanQrCodeViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::ScheduledTransactionsViewModel)
    viewModelOf(::ScheduledTransactionHistoryViewModel)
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
    viewModelOf(::AccountDetailsViewModel)
    viewModelOf(::CategorySelectViewModel)
    viewModelOf(::AccountEditViewModel)
    viewModelOf(::InterestRateSetupViewModel)

    viewModelOf(::CalendarViewModel)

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
            get(),
            get(),
            getAll<PreferenceBackupRestore>(),
            get(),
            get(),
            get()
        )
    }

    // Budgets
    viewModelOf(::BudgetsViewModel)
    viewModelOf(::BudgetDetailsViewModel)
    viewModelOf(::BudgetEditViewModel)
    // Transactions list
    viewModelOf(::TransactionsListViewModel)

    viewModelOf(::ApplicationAppearanceViewModel)
}

val viewModelScopedModule = module {
    singleOf(::AccountDetailsUseCaseFactoryImpl).bind<AccountDetailsUseCaseFactory>()
    singleOf(::AccountUiModelFactoryImpl).bind<AccountUiModelFactory>()
    singleOf(::CategoryUiModelFactoryImpl).bind<CategoryUiModelFactory>()
    singleOf(::ScheduleOverdueCalculatorImpl).bind<ScheduleOverdueCalculator>()
}

expect val synchronizationModule: Module
expect val cloudBackupModule: Module

val sharedCloudBackupModule = module {
    factoryOf(::CloudStorageFactoryImpl).bind<CloudStorageFactory>()
    factory {
        DatabaseBackupProcessor(
            notifier = get(),
            authenticator = get(named("GenericCloudStorageAuthenticator")),
            preferences = get(),
            cloudStorageFactory = get(),
            timeService = get(),
            fileManager = get(),
            database = get(),
            reportEnumerator = get(),
            storageProvider = get(),
            syncPreferences = get(),
            preferencesToBackup = getAll(),
            platform = get(),
            crashLogger = get()
        )
    }.bind<DatabaseBackupProcessor>()
}

val calendarModule = module {
    factoryOf(::CalendarUseCasesImpl).bind<CalendarUseCases>()
}

val jsonModule = module {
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
}

expect val networkModule: Module

//internal val loanCalculatorModule = module {
//    viewModelOf(::LoanCalculatorViewModel)
//}
//
//internal val projectionModule = module {
//    viewModelOf(::ProjectionViewModel)
//}
//
//internal val accountProjectionModule = module {
//    viewModelOf(::AccountProjectionViewModel)
//}
//
//internal val currenciesModule = module {
//    factoryOf(::CurrencyInfoRepositoryImpl).bind<CurrencyInfoRepository>()
//    viewModelOf(::CurrencyListViewModel)
//    viewModelOf(::CurrencyViewModel)
//}
