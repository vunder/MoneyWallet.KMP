package ru.alexeystarchikov.moneywallet.calendar.useCases

import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.util.Date

class GetTransactionsUseCase(private val database: MoneyWalletDatabase) {
    suspend operator fun invoke(date: Date): List<Transaction> {
        val query = SimpleSQLiteQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)=date(?) ORDER BY Date",
            arrayOf(DateTypeConverter.toString(date))
        )
        return database.transactionDao.getTransactionsFlow(query).first()
    }
}
