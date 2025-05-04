package ru.alexeystarchikov.moneywallet.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.AccountInterestParameters
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth
import kotlin.uuid.Uuid

class GetAccountInterestInfoUseCaseImpl(
    private val database: IMoneyWalletDatabase
) : GetAccountInterestInfoUseCase {
    override suspend operator fun invoke(accountId: Uuid): AccountInterestParameters {
        val schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
            ?: return AccountInterestParameters(null, null, null, null)

        if (!schedule.isExecuteAutomatically)
            return AccountInterestParameters(null, null, null, null)

        return AccountInterestParameters(
            day = schedule.date.dayOfMonth,
            lastDayOfMonth = schedule.date.dayOfMonth == schedule.date.daysInMonth(),
            hour = schedule.date.hour,
            minute = schedule.date.minute
        )
    }
}