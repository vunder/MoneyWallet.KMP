package ru.alexeystarchikov.moneywallet.calendar.useCases

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase

class CalendarUseCases(database: MoneyWalletDatabase) {
    val getMonthlyEventUseCase = GetMonthlyEventUseCase(database)
    val getScheduledTransactionsUseCase = GetScheduledTransactionsUseCase(database)
    val getTransactionsUseCase = GetTransactionsUseCase(database)
}
