package ru.alexeystarchikov.moneywallet.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class GetAccountInterestInfoUseCaseImpl(
    private val database: MoneyWalletDatabase
) : GetAccountInterestInfoUseCase {
     override operator fun invoke(accountId: UUID): Triple<Int?, Int?, Int?> {
        val schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
            ?: return Triple(null, null, null)

         if (!schedule.isExecuteAutomatically)
             return Triple(null, null, null)

         val calendar = Calendar.getInstance(Locale.getDefault()).apply {
             time = schedule.date
         }

        return Triple(calendar[Calendar.DAY_OF_MONTH], calendar[Calendar.HOUR_OF_DAY], calendar[Calendar.MINUTE])
    }
}