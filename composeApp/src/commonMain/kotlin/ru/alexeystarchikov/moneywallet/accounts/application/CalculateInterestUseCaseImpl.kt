package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

class CalculateInterestUseCaseImpl(
    private val database: IMoneyWalletDatabase
) : CalculateInterestUseCase {
    override suspend operator fun invoke(
        accountId: Uuid,
        rate: Double,
        fromDate: LocalDate,
        toDate: LocalDate
    ): BigDecimal {
        val startDateString = DateTypeConverter.toString(fromDate.atTime(0, 0))

        val startBalance = database.transactionDao.sumTransactions(
            RoomRawQuery("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date<?") {
                it.bindText(1, accountId.asString())
                it.bindText(2, startDateString)
            }
        )

        var nextDay = fromDate.plus(1, DateTimeUnit.DAY)

        var interest = BigDecimal.zero()
        val sql =
            "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date>=? AND Date<?"
        val dailyRate = BigDecimal.fromDouble(rate / 100.0 / 365.0)
        while (nextDay <= toDate) {
            val dayChanges = database.transactionDao.sumTransactions(
                RoomRawQuery(sql) {
                    it.bindText(1, accountId.asString())
                    it.bindText(2, startDateString)
                    it.bindText(3, DateTypeConverter.toString(nextDay.atTime(0, 0, 0)))
                }
            )
            interest += (dayChanges + startBalance) * dailyRate

            nextDay = nextDay.plus(1, DateTimeUnit.DAY)
        }

        return interest
    }
}
