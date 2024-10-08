package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.sqlite.db.SimpleSQLiteQuery
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class CalculateInterestUseCaseImpl(
    private val database: MoneyWalletDatabase
) : CalculateInterestUseCase {
    override fun invoke(accountId: UUID, rate: Double, fromDate: Date, toDate: Date): BigDecimal {
        val calendarFrom = Calendar.getInstance(Locale.getDefault()).apply {
            time = fromDate
            resetTime()
        }
        val startDateString = DateTypeConverter.toString(calendarFrom.time)

        val startBalance = database.transactionDao.sumTransactions(
            SimpleSQLiteQuery(
                "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date<?",
                arrayOf(accountId.asString(), startDateString)
            )
        )

        val calendarTo = Calendar.getInstance(Locale.getDefault()).apply {
            time = calendarFrom.time
            // Adding one day to make "right border" the beginning of the next day
            add(Calendar.DATE, 1)
        }
        val endDate = Calendar.getInstance(Locale.getDefault()).apply {
            time = toDate
            resetTime()
            // Adding one day to make "right border" the beginning of the next day
            add(Calendar.DATE, 1)
        }.time

        var interest = BigDecimal.ZERO
        val sql =
            "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date>=? AND Date<?"
        val dailyRate = BigDecimal.valueOf(rate / 100.0 / 365.0)
        while (calendarTo.time < endDate) {
            val dayChanges = database.transactionDao.sumTransactions(
                SimpleSQLiteQuery(
                    sql,
                    arrayOf(
                        accountId.asString(),
                        startDateString,
                        DateTypeConverter.toString(calendarTo.time)
                    )
                )
            )
            interest += (dayChanges + startBalance) * dailyRate

            calendarTo.add(Calendar.DATE, 1)
        }

        return interest
    }
}