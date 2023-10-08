package ru.alexeystarchikov.moneywallet.calendar.useCases

import android.util.Log
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.Date

class GetScheduledTransactionsUseCase(
    private val database: MoneyWalletDatabase
) {
    suspend operator fun invoke(
        date: Date,
        preserveDecimals: Boolean
    ): List<ScheduleDetails> =
        database.scheduledTransactionDao
            .getScheduleOnDate(DateTypeConverter.toString(date))
            .onEach { details ->
                details.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
            }
            .take(1)
            .first()

    init {
        Log.d("", "ctor")
    }
}
