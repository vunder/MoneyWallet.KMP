package ru.alexeystarchikov.moneywallet.viewModels

import android.text.format.DateUtils
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.DateFormat
import javax.inject.Inject

class DepositAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    private val timeService: TimeService
) : AccountDetailsViewModel(database) {
    override suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val now = timeService.getCurrent()
        val startDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_START_DATE,
            now.time
        )
        val endDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_END_DATE,
            now.time
        )
        val rate =
            AccountHelper.getValue(account.additionalInfo, Account.INTEREST_RATE_INFO, 0.0)
        if (startDate != endDate && rate > 0) {
            result.add("interest_rate" to "$rate%")
            result.add(
                "deposit_end_date" to DateFormat.getDateInstance(DateFormat.SHORT).format(endDate)
            )

            val daysBetween = 1 + (endDate.time - startDate.time) / 1000.0 / 60.0 / 60.0 / 24.0
            val periodRate = BigDecimal.valueOf(daysBetween * rate / 365.0 / 100.0)
            val balance = account.balance ?: mDatabase.accountDao.getBalance(account.id)
            val interest = balance.multiply(periodRate)
            if (interest != BigDecimal.ZERO) {
                result.add("possible_interest" to currency.amountToText(interest))
                val foo =
                    endDate.time - timeService.getCurrent().timeInMillis / 1000.0 / 60.0 / 60.0 / 24.0
                result.add(
                    "interest_after" to (DateUtils.getRelativeTimeSpanString(
                        endDate.time,
                        timeService.getCurrent().timeInMillis,
                        if (foo > 30) DateUtils.WEEK_IN_MILLIS else DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_ALL or DateUtils.FORMAT_ABBREV_RELATIVE
                    )?.toString() ?: "")
                )
            }
        }
    }
}
