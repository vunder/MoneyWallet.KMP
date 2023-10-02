package ru.alexeystarchikov.moneywallet.calendar.useCases

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.Date

class GetTransactionsUseCase(private val database: MoneyWalletDatabase) {
    suspend operator fun invoke(date: Date, preserveDecimals: Boolean): List<TransactionDetails> {
        return combine(
            database.transactionDao.getTransactionsDetails(date),
            database.accountRepo.allWithCurrency
        ) { transactions, accounts ->
            accounts.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
            transactions.forEach { item ->
                item.currency =
                    accounts.firstOrNull { it.account.id == item.transaction.accountId }?.currency
                        ?: Currency.UNKNOWN
            }
            transactions
        }.first()
    }
}
