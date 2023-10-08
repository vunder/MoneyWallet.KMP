package ru.alexeystarchikov.moneywallet.calendar.useCases

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import java.util.Date

class GetTransactionsUseCase(private val database: MoneyWalletDatabase) {
    suspend operator fun invoke(date: Date, preserveDecimals: Boolean): List<TransactionDetails> =
        database.transactionDao
            .getTransactionsDetails(date)
            .onEach { transactions ->
                transactions.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
            }
            .take(1)
            .first()
}
