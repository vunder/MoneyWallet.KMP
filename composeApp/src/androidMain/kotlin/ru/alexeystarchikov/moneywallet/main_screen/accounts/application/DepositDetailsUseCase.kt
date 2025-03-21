package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import android.text.format.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import kotlin.math.pow

class DepositDetailsUseCase(
    database: MoneyWalletDatabase,
    private val timeService: TimeService
) : DefaultAccountDetailsUseCase(database) {
    override suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val now = timeService.getLocalDateTime()
        val startDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_START_DATE,
            now
        )
        val endDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_END_DATE,
            now
        )
        val rate =
            AccountHelper.getValue(account.additionalInfo, Account.INTEREST_RATE_INFO, 0.0)
        if (startDate < endDate && rate > 0) {
            result.add("interest_rate" to "$rate%")
            result.add(
                "deposit_end_date" to endDate.toString()
            )

            var months = 0
            val endCalendar = endDate.date.minus(1, DateTimeUnit.DAY).atTime(endDate.time)
            var calendar = startDate
            while (calendar < endCalendar) {
                ++months
                calendar = calendar.date.plus(1, DateTimeUnit.MONTH).atTime(calendar.time)
            }

            val balance = account.balance ?: database.accountDao.getBalance(account.id)
            val factor = BigDecimal.valueOf(1 + rate / 12.0 / 100.0).pow(months)
            val interest = balance.multiply(factor).subtract(balance)

            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2)) {
                result.add("possible_interest" to currency.amountToText(interest))
                val daysDifference = timeService.getLocalDate().daysUntil(endDate.date)
                result.add(
                    "interest_after" to (DateUtils.getRelativeTimeSpanString(
                        endDate.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds(),
                        timeService.getLocalDateTime().toInstant(TimeZone.currentSystemDefault())
                            .toEpochMilliseconds(),
                        if (daysDifference > 7) DateUtils.WEEK_IN_MILLIS else DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_ALL or DateUtils.FORMAT_ABBREV_RELATIVE
                    )?.toString() ?: "")
                )
            }
        }
    }
}
