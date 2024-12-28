package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class CalculateInterestUseCaseImpl(
    private val database: MoneyWalletDatabase
) : CalculateInterestUseCase {
    override fun invoke(
        accountId: Uuid,
        rate: Double,
        fromDate: LocalDate,
        toDate: LocalDate
    ): BigDecimal {
        val startDateString = DateTypeConverter.toString(fromDate.atTime(0, 0))

        val startBalance = database.transactionDao.sumTransactions(
            SimpleSQLiteQuery(
                "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date<?",
                arrayOf(accountId.asString(), startDateString)
            )
        )

        var calendarTo = fromDate.plus(1, DateTimeUnit.DAY)

        var interest = BigDecimal.ZERO
        val sql =
            "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date>=? AND Date<?"
        val dailyRate = BigDecimal.valueOf(rate / 100.0 / 365.0)
        while (calendarTo <= toDate) {
            val dayChanges = database.transactionDao.sumTransactions(
                SimpleSQLiteQuery(
                    sql,
                    arrayOf(
                        accountId.asString(),
                        startDateString,
                        DateTypeConverter.toString(calendarTo.atTime(0, 0, 0))
                    )
                )
            )
            interest += (dayChanges + startBalance) * dailyRate

            calendarTo = calendarTo.plus(1, DateTimeUnit.DAY)
        }

        return interest
    }
}