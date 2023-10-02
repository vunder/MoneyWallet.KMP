package ru.alexeystarchikov.moneywallet.calendar.useCases

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    ): List<ScheduleDetails> {
        return combine(
            database.scheduledTransactionDao
                .getScheduleOnDate(DateTypeConverter.toString(date)),
            database.currencyRepo.observeAll
        ) { details, currencies ->
            currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
            val mainCurrency = currencies.first { it.isMain }
            details.forEach { item ->
                item.currency =
                    currencies.firstOrNull { it.id == item.transaction.accountId }
                        ?: mainCurrency
            }
            details
        }
            .take(1)
            .first()
    }
}
