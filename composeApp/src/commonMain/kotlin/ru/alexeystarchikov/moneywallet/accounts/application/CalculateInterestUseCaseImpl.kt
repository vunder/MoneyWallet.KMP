package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestResult
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.DECIMAL_MODE
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

class CalculateInterestUseCaseImpl(
    private val database: IMoneyWalletDatabase
) : CalculateInterestUseCase {
    override suspend operator fun invoke(
        accountId: Uuid,
        tiers: InterestTiers,
        fromDate: LocalDate,
        toDate: LocalDate
    ): InterestResult {
        val startDateString = DateTypeConverter.toString(fromDate.atTime(0, 0))

        val startBalance = database.transactionDao.sumTransactions(
            RoomRawQuery("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date<?") {
                it.bindBlob(1, accountId.toByteArray())
                it.bindText(2, startDateString)
            }
        )

        var nextDay = fromDate.plus(1, DateTimeUnit.DAY)

        var interest = BigDecimal.zero()
        var balanceSum = BigDecimal.zero()
        var days = 0
        val sql =
            "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date>=? AND Date<?"
        while (nextDay <= toDate) {
            val dayChanges = database.transactionDao.sumTransactions(
                RoomRawQuery(sql) {
                    it.bindBlob(1, accountId.toByteArray())
                    it.bindText(2, startDateString)
                    it.bindText(3, DateTypeConverter.toString(nextDay.atTime(0, 0, 0)))
                }
            )
            val dayBalance = dayChanges + startBalance
            interest += tiers.yearlyInterest(dayBalance).divide(DAYS_IN_YEAR, DECIMAL_MODE)
            balanceSum += dayBalance
            days++

            nextDay = nextDay.plus(1, DateTimeUnit.DAY)
        }

        val average = if (days > 0) balanceSum.divide(BigDecimal.fromInt(days), DECIMAL_MODE) else BigDecimal.zero()
        return InterestResult(interest, average, days)
    }

    private companion object {
        val DAYS_IN_YEAR: BigDecimal = BigDecimal.fromInt(365)
    }
}
