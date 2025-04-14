package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.application.AnalyticsPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ConfirmationsPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.DataExportPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.SecurityPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.StringResourceProviderImpl
import ru.alexeystarchikov.moneywallet.application.SynchronizationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.TransactionPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.data.TimeServiceImpl
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.Crypto
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.getPlatform
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsStorageImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsUseCasesImpl
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

expect val platformModule: Module

val sharedModule = module {
    viewModelOf(::AppAboutViewModel)
    viewModelOf(::AmountViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::ProjectsViewModel)
    viewModelOf(::TagsViewModel)

    // Internal infrastructure
//    single<AuthLayerWrapper>(named("OneDrive")) {
//        MSALWrapperImpl("OneDriveMSALWrapper", arrayOf("files.readwrite"))
//    }
//    singleOf(::CurrencyInfoRepositoryImpl).bind<CurrencyInfoRepository>()
//    singleOf(::StoreCheck).bind<AppStoreCheck>()
    singleOf(::TimeServiceImpl).bind<TimeService>()
//    singleOf(::AppTracerConfiguratorImpl).bind<AppTracerConfigurator>()
    singleOf(::AnalyticsPreferenceAccessorImpl)
        .bind<AnalyticsPreferenceAccessor>()
        .bind<PreferenceBackupRestore>()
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
    singleOf(::SecurityPreferenceAccessorImpl).bind<SecurityPreferenceAccessor>()
    singleOf(::DashboardTotalsStorageImpl).bind<DashboardTotalsStorage>()
//    singleOf(::WidgetHelperImpl).bind<WidgetHelper>()
//    singleOf(::BackgroundWorkerHelperImpl).bind<BackgroundWorkerHelper>()
    singleOf(::StringResourceProviderImpl).bind<StringResourceProvider>()
    factory<Platform> { getPlatform() }
    factory<Crypto> { getCrypto() }
}

val transactionProcessingModule = module {
    factoryOf(::MemoProcessorImpl).bind<MemoProcessor>()
    factoryOf(::TransactionsUseCasesImpl).bind<TransactionsUseCasesFactory>()
}

expect val databaseModule: Module