package ru.alexeystarchikov.moneywallet.accounts.application

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.math.min
import kotlin.uuid.Uuid

class SetAccountInterestInfoUseCaseImpl(
    private val database: MoneyWalletDatabase
) : SetAccountInterestInfoUseCase {
    override suspend operator fun invoke(accountId: Uuid, day: Int, hour: Int, minute: Int): Boolean {
        var schedule = database.scheduledTransactionDao.getAccountInterestSchedule(accountId)
        if (schedule == null && day == 0)
            return false

        var updated = false
        if (schedule == null) {
            val now = currentLocalDateTime()
            val maxDay = now.daysInMonth()
            var calendar = LocalDateTime(now.year, now.month, min(day, maxDay), hour, minute)
            if (calendar < now)
                calendar = calendar.date.plus(1, DateTimeUnit.MONTH).atTime(calendar.time)
            schedule = ScheduledTransaction(
                id = Uuid.new(),
                accountId = accountId,
                date = calendar,
                nextPayDate = calendar,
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
            var calendar = schedule.date
            if (!schedule.isExecuteAutomatically
                || calendar.dayOfMonth != day
                || calendar.hour != hour
                || calendar.minute != minute
            ) {
                val maxDay = calendar.daysInMonth()
                calendar =
                    LocalDateTime(calendar.year, calendar.month, min(day, maxDay), hour, minute)
                if (calendar < currentLocalDateTime())
                    calendar = calendar.date.plus(1, DateTimeUnit.MONTH).atTime(calendar.time)

                schedule.date = calendar
                schedule.nextPayDate = calendar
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