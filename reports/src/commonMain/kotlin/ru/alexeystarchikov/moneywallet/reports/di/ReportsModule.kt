package ru.alexeystarchikov.moneywallet.reports.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.reports.application.ReportCalculatorFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportConfigLoaderImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportQueryConditionBuilderFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory

val reportsModule = module {
    singleOf(::ReportConfigLoaderImpl).bind<ReportConfigLoader>()
    singleOf(::ReportQueryConditionBuilderFactoryImpl).bind<ReportQueryConditionBuilderFactory>()
    singleOf(::ReportCalculatorFactoryImpl).bind<ReportCalculatorFactory>()
    singleOf(::ReportEnumeratorImpl).bind<ReportEnumerator>()

    viewModel { ReportsViewModel(get(), get()) }
    viewModelOf(::ReportDetailsViewModel)
    viewModelOf(::ReportSettingsViewModel)
}
