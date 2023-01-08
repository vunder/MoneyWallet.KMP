package ru.alexeystarchikov.moneywallet.viewModels

import android.text.format.DateUtils
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.DateFormat
import java.util.*
import javax.inject.Inject

class CreditCardAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    private val timeService: TimeService
) : AccountDetailsViewModel(database) {
    override suspend fun mapAdditionalDetails(account: Account, currency: Currency): Map<String, String> {
        val result = mutableMapOf<String, String>()

        val confirmedBalance = mDatabase.accountDao.getConfirmedBalance(account.id).first()
        result["ConfirmedBalance"] = currency.amountToText(confirmedBalance)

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
        if (gracePeriod > 0 && gracePeriodDay > 0) {
            result[Account.GRACE_PERIOD] = gracePeriod.toString()
//            result[Account.GRACE_PERIOD_DAY] = gracePeriodDay.toString()

            // Statement date
            val calendar = timeService.getCurrent()
            // If current day is before statement - going month back
            if (calendar[Calendar.DAY_OF_MONTH] < gracePeriodDay)
                calendar.add(Calendar.MONTH, -1)
            calendar[Calendar.DAY_OF_MONTH] = gracePeriodDay
            val statementDate = calendar.time
            result["StatementDate"] =
                DateFormat.getDateInstance(DateFormat.SHORT).format(statementDate)
            val statementBalance =
                mDatabase.accountDao.getBalanceBeforeDate(account.id, statementDate)
            // If statement balance is negative - there is credit debt
            if (statementBalance < BigDecimal.ZERO) {
                result["StatementDateBalance"] = currency.amountToText(statementBalance)
                // Grace period expiration date
                when (gracePeriod) {
                    30 -> calendar.add(Calendar.MONTH, 1)
                    60 -> calendar.add(Calendar.MONTH, 2)
                    90 -> calendar.add(Calendar.MONTH, 3)
                    120 -> calendar.add(Calendar.MONTH, 4)
                    else -> calendar.add(Calendar.DATE, gracePeriod)
                }
                val graceExpirationDate = calendar.time

                result["DaysToPayback"] = DateUtils.getRelativeTimeSpanString(
                    graceExpirationDate.time,
                    timeService.getCurrent().timeInMillis,
                    DateUtils.DAY_IN_MILLIS,
                    DateUtils.FORMAT_ABBREV_ALL
                )?.toString() ?: ""

                result["GracePeriodExpirationDate"] =
                    DateFormat.getDateInstance(DateFormat.SHORT).format(graceExpirationDate)

                val incomeAfterStatement = mDatabase.accountDao.getIncomesBetween(
                    account.id,
                    statementDate,
                    timeService.getCurrent().time
                )
                val debt = statementBalance + incomeAfterStatement
                result["StatementDebt"] = currency.amountToText(debt)
            }
        }
        return result
    }
}
