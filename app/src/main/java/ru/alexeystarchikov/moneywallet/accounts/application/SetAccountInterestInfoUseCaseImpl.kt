package ru.alexeystarchikov.moneywallet.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

class SetAccountInterestInfoUseCaseImpl @Inject constructor(
    private val database: MoneyWalletDatabase
) : SetAccountInterestInfoUseCase {
    override fun invoke(accountId: UUID, day: Int, hour: Int, minute: Int): Boolean {
        var schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
        if (schedule == null && day == 0)
            return false

        var updated = false
        if (schedule == null) {
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                this[Calendar.DAY_OF_MONTH] = min(day, maxDay)
                this[Calendar.HOUR_OF_DAY] = hour
                this[Calendar.MINUTE] = minute
                if (this.time < Date())
                    add(Calendar.MONTH, 1)
            }
            schedule = ScheduledTransaction(
                accountId = accountId,
                date = calendar.time,
                nextPayDate = calendar.time,
                type = ScheduleType.AccountInterest,
                isExecuteAutomatically = true
            )

            database.scheduledTransactionDao.add(schedule)
            schedule.updateHistory(
                database,
                null,
                emptyList(),
                emptyList(),
                ScheduleEditHistory.Create,
                increaseTime = false
            )
            updated = true
        } else if (day == 0) {
            schedule.isExecuteAutomatically = false
            database.scheduledTransactionDao.update(schedule)
            updated = true
        } else {
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                time = schedule.date
            }
            if (!schedule.isExecuteAutomatically
                || calendar[Calendar.DAY_OF_MONTH] != day
                || calendar[Calendar.HOUR_OF_DAY] != hour
                || calendar[Calendar.MINUTE] != minute
            ) {
                val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                calendar.time = Date()
                calendar[Calendar.DAY_OF_MONTH] = min(day, maxDay)
                calendar[Calendar.HOUR_OF_DAY] = hour
                calendar[Calendar.MINUTE] = minute
                if (calendar.time < Date())
                    calendar.add(Calendar.MONTH, 1)

                schedule.date = calendar.time
                schedule.nextPayDate = calendar.time
                schedule.isExecuteAutomatically = true
                schedule.payedCount = 0
                database.scheduledTransactionDao.update(schedule)
                schedule.updateHistory(
                    database,
                    null,
                    emptyList(),
                    emptyList(),
                    ScheduleEditHistory.Edit,
                    increaseTime = false
                )
                updated = true
            }
        }
        return updated
    }
}