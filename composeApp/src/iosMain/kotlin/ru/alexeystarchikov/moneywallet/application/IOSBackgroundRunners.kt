package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionProcessor

fun runScheduledTransactions() {
    val hour = currentLocalDateTime().hour
    if (hour !in 8..22)
        return

    val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(
            getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
        )
    )
    val memoProcessor = MemoProcessorImpl(StringResourceProviderImpl())
    val calculateInterestUseCase = CalculateInterestUseCaseImpl(database)
    val widgetHelper = IOSWidgetHelper()
    val notifier = IOSScheduledTransactionsNotifier()
    val permissionsController = IOSPermissionsController()
    print("ScheduledTransactionProcessorRunnerKt.run()")
    runBlocking {
        ScheduledTransactionProcessor(
            memoProcessor,
            calculateInterestUseCase,
            widgetHelper,
            notifier,
            permissionsController
        ).process(database, null)
    }
}

fun runDatabaseMaintenance() {
//    val database = MoneyWalletDatabase(
//        MoneyWalletDatabaseInternal.createInstance(
//            getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
//        )
//    )
//    val memoProcessor = MemoProcessorImpl(StringResourceProviderImpl())
//    val calculateInterestUseCase = CalculateInterestUseCaseImpl(database)
//    val widgetHelper = IOSWidgetHelper()
//    val notifier = IOSScheduledTransactionsNotifier()
//    val permissionsController = IOSPermissionsController()
//    print("ScheduledTransactionProcessorRunnerKt.run()")
//    runBlocking {
//        ScheduledTransactionProcessor(
//            memoProcessor,
//            calculateInterestUseCase,
//            widgetHelper,
//            notifier,
//            permissionsController
//        ).process(database, null)
//    }
}
