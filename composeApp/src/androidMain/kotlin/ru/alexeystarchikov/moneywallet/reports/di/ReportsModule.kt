package ru.alexeystarchikov.moneywallet.reports.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.CustomReportStorageProviderImpl
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.application.ReportCalculatorFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportConfigLoaderImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator

val reportsModule = module {
    singleOf(::CustomReportStorageProviderImpl).bind<CustomReportStorageProvider>()
    singleOf(::ReportEnumeratorImpl).bind<ReportEnumerator>()
    singleOf(::ReportConfigLoaderImpl).bind<ReportConfigLoader>()
    singleOf(::ReportCalculatorFactoryImpl).bind<ReportCalculatorFactory>()
}