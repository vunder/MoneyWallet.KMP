package ru.alexeystarchikov.moneywallet.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import kotlin.uuid.Uuid

class GetAccountInterestInfoUseCaseImpl(
    private val database: IMoneyWalletDatabase
) : GetAccountInterestInfoUseCase {
     override suspend operator fun invoke(accountId: Uuid): Triple<Int?, Int?, Int?> {
        val schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
            ?: return Triple(null, null, null)

         if (!schedule.isExecuteAutomatically)
             return Triple(null, null, null)

        return Triple(schedule.date.dayOfMonth, schedule.date.hour, schedule.date.minute)
    }
}