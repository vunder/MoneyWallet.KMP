package ru.alexeystarchikov.moneywallet.viewModels

import android.text.format.DateUtils
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.text.DateFormat
import java.util.*
import javax.inject.Inject

class CreditCardAccountDetailsViewModel @Inject constructor(database: MoneyWalletDatabase) :
    AccountDetailsViewModel(database) {
    override fun mapAdditionalDetails(account: Account, currency: Currency): Map<String, String> {
        val result = mutableMapOf<String, String>()

        val creditLimit = AccountHelper.getValue(
            account.additionalInfo,
            Account.CREDIT_LIMIT_INFO,
            BigDecimal.ZERO
        )
        if (creditLimit != BigDecimal.ZERO)
            result[Account.CREDIT_LIMIT_INFO] = currency.amountToText(creditLimit)

        val gracePeriod = AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD, 0)
        val gracePeriodDay =
            AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD_DAY, 1)
        // Statement date
        if (gracePeriod > 0 && gracePeriodDay > 0) {
            result[Account.GRACE_PERIOD] = gracePeriod.toString()
            result[Account.GRACE_PERIOD_DAY] = gracePeriodDay.toString()
            val calendar = Calendar.getInstance(Locale.getDefault())
            // If current day is before statement - going month back
            if (calendar[Calendar.DAY_OF_MONTH] < gracePeriodDay)
                calendar.add(Calendar.MONTH, -1)
            calendar[Calendar.DAY_OF_MONTH] = gracePeriodDay
            result["StatementDate"] =
                DateFormat.getDateInstance(DateFormat.SHORT).format(calendar.time)
            result["StatementDateRelative"] = DateUtils.getRelativeTimeSpanString(
                calendar.timeInMillis,
                Calendar.getInstance(Locale.getDefault()).timeInMillis,
                DateUtils.DAY_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_ALL
            ).toString()
            when (gracePeriod) {
                30 -> calendar.add(Calendar.MONTH, 1)
                60 -> calendar.add(Calendar.MONTH, 2)
                90 -> calendar.add(Calendar.MONTH, 3)
                120 -> calendar.add(Calendar.MONTH, 4)
                else -> calendar.add(Calendar.DATE, gracePeriod)
            }
            result["LastGracePeriodDate"] =
                DateFormat.getDateInstance(DateFormat.SHORT).format(calendar.time)
            result["LastGracePeriodDateRelative"] = DateUtils.getRelativeTimeSpanString(
                calendar.timeInMillis,
                Calendar.getInstance(Locale.getDefault()).timeInMillis,
                DateUtils.DAY_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_ALL
            ).toString()
        }
        return result
    }
}
