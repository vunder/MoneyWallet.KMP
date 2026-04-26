package ru.alexeystarchikov.moneywallet.di

import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.koin.dsl.KoinAppDeclaration
import ru.alexeystarchikov.moneywallet.accounts.di.accountsModule
import ru.alexeystarchikov.moneywallet.currencies.currenciesModule
import ru.alexeystarchikov.moneywallet.loanCalculator.loanCalculatorModule
import ru.alexeystarchikov.moneywallet.main_screen.di.appRateModule
import ru.alexeystarchikov.moneywallet.projection.accountProjectionModule
import ru.alexeystarchikov.moneywallet.projection.projectionModule
import ru.alexeystarchikov.moneywallet.reports.di.reportsModule
import ru.alexeystarchikov.moneywallet.transaction_edit.di.transactionEditModule

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        printLogger(Level.ERROR)
        config?.invoke(this)
        modules(
            sharedModule,
            accountsModule,
            appRateModule,
            transactionEditModule,
            transactionProcessingModule,
            platformModule,
            databaseModule,
            reportsModule,
            viewModelsModule,
            viewModelScopedModule,
            synchronizationModule,
            sharedCloudBackupModule,
            cloudBackupModule,
            calendarModule,
            jsonModule,
            networkModule,
            loanCalculatorModule,
            projectionModule,
            accountProjectionModule,
            currenciesModule
        )
    }
}
