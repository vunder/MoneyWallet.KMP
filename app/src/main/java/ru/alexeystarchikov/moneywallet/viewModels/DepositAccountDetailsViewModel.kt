package ru.alexeystarchikov.moneywallet.viewModels

import android.text.format.DateUtils
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.DateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

@HiltViewModel
class DepositAccountDetailsViewModel @Inject constructor(
    private val timeService: TimeService,
    database: MoneyWalletDatabase,
    savedStateHandle: SavedStateHandle
) : AccountDetailsViewModel(database,savedStateHandle) {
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
        if (startDate < endDate && rate > 0) {
            result.add("interest_rate" to "$rate%")
            result.add(
                "deposit_end_date" to DateFormat.getDateInstance(DateFormat.SHORT).format(endDate)
            )

            var months = 0
            val endCalendar = Calendar.getInstance().apply {
                time = endDate
                add(Calendar.DATE, -1)
            }
            val calendar = Calendar.getInstance().apply { time = startDate }
            while (calendar.time < endCalendar.time) {
                ++months
                calendar.add(Calendar.MONTH, 1)
            }

            val balance = account.balance ?: database.accountDao.getBalance(account.id)
            val multiplicator = BigDecimal.valueOf(1 + rate / 12.0 / 100.0).pow(months)
            val interest = balance.multiply(multiplicator).subtract(balance)

            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2)) {
                result.add("possible_interest" to currency.amountToText(interest))
                val daysDifference =
                    (endDate.time - timeService.getCurrent().timeInMillis) / 1000.0 / 60.0 / 60.0 / 24.0
                result.add(
                    "interest_after" to (DateUtils.getRelativeTimeSpanString(
                        endDate.time,
                        timeService.getCurrent().timeInMillis,
                        if (daysDifference > 7) DateUtils.WEEK_IN_MILLIS else DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_ALL or DateUtils.FORMAT_ABBREV_RELATIVE
                    )?.toString() ?: "")
                )
            }
        }
    }
}
