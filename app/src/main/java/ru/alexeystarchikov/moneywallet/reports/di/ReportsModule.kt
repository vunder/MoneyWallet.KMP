package ru.alexeystarchikov.moneywallet.reports.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.reports.application.ReportCalculatorFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportConfigLoaderImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor

val reportsModule = module {
    singleOf(::ReportEnumeratorImpl).bind<ReportEnumerator>()
    singleOf(::ReportConfigLoaderImpl).bind<ReportConfigLoader>()
    singleOf(::ReportCalculatorFactoryImpl).bind<ReportCalculatorFactory>()
}

@Module
@InstallIn(ViewModelComponent::class)
class ReportsModule {
    @Provides
    fun providesReportEnumerator(@ApplicationContext context: Context): ReportEnumerator =
        ReportEnumeratorImpl(context)

    @Provides
    fun providesReportConfigLoader(@ApplicationContext context: Context): ReportConfigLoader =
        ReportConfigLoaderImpl(context)

    @Provides
    fun providesReportCalculatorFactory(
        database: MoneyWalletDatabase,
        preferenceAccessor: TransactionPreferenceAccessor
    ): ReportCalculatorFactory =
        ReportCalculatorFactoryImpl(database, preferenceAccessor)
}