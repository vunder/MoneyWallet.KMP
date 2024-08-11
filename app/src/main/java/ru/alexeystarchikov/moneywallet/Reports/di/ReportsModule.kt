package ru.alexeystarchikov.moneywallet.Reports.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import ru.alexeystarchikov.moneywallet.Reports.application.ReportConfigLoaderImpl
import ru.alexeystarchikov.moneywallet.Reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor

@Module
@InstallIn(ViewModelComponent::class)
class ReportsModule {
    @Provides
    fun providesReportEnumerator(@ApplicationContext context: Context): ReportEnumerator =
        ReportEnumeratorImpl(context)

    @Provides
    fun providesReportConfigLoader(@ApplicationContext context: Context): ReportConfigLoader =
        ReportConfigLoaderImpl(context)
}