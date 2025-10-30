package ru.alexeystarchikov.moneywallet.calendar.useCases

import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase

interface CalendarUseCases {
    val getMonthlyEventUseCase: GetMonthlyEventUseCase
}

class CalendarUseCasesImpl(database: IMoneyWalletDatabase) : CalendarUseCases {
    override val getMonthlyEventUseCase = GetMonthlyEventUseCaseImpl(database)
}
