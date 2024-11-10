package ru.alexeystarchikov.moneywallet.accounts.application

import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase

class GetAccountInterestInfoUseCaseImpl(
    private val database: MoneyWalletDatabase
) : GetAccountInterestInfoUseCase {
     override operator fun invoke(accountId: Uuid): Triple<Int?, Int?, Int?> {
        val schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
            ?: return Triple(null, null, null)

         if (!schedule.isExecuteAutomatically)
             return Triple(null, null, null)

        return Triple(schedule.date.dayOfMonth, schedule.date.hour, schedule.date.minute)
    }
}