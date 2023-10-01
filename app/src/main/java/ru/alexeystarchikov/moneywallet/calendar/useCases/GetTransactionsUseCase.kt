package ru.alexeystarchikov.moneywallet.calendar.useCases

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import java.util.Date

class GetTransactionsUseCase(private val database: MoneyWalletDatabase) {
    suspend operator fun invoke(date: Date): List<TransactionDetails> {
        return database.transactionDao.getTransactionsDetails(date).first()
    }
}
