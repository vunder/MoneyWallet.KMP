package ru.alexeystarchikov.moneywallet.viewModels

import android.text.format.DateUtils
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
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

@HiltViewModel
class CreditCardAccountDetailsViewModel @Inject constructor(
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

        val confirmedBalance = database.accountDao.getConfirmedBalance(account.id).first()
        result.add("confirmed_balance" to currency.amountToText(confirmedBalance))

        val creditLimit = AccountHelper.getValue(
            account.additionalInfo,
            Account.CREDIT_LIMIT_INFO,
            BigDecimal.ZERO
        )
        if (creditLimit != BigDecimal.ZERO)
            result.add("credit_limit" to currency.amountToText(creditLimit))

        val gracePeriod = AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD, 0)
        val gracePeriodDay =
            AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD_DAY, 1)
        if (gracePeriod > 0 && gracePeriodDay > 0) {
            result.add("grace_period" to gracePeriod.toString())

            // Statement date
            val calendar = timeService.getCurrent()
            // If current day is before statement - going month back
            if (calendar[Calendar.DAY_OF_MONTH] < gracePeriodDay)
                calendar.add(Calendar.MONTH, -1)
            calendar[Calendar.DAY_OF_MONTH] = gracePeriodDay
            val statementDate = calendar.time
            result.add(
                "statement_date" to
                        DateFormat.getDateInstance(DateFormat.SHORT).format(statementDate)
            )
            val statementBalance =
                database.accountDao.getBalanceBeforeDate(account.id, statementDate).first()
            // If statement balance is negative - there is credit debt
            if (statementBalance < BigDecimal.ZERO) {
                result.add("statement_date_balance" to currency.amountToText(statementBalance))
                // Grace period expiration date
                when (gracePeriod) {
                    30 -> calendar.add(Calendar.MONTH, 1)
                    60 -> calendar.add(Calendar.MONTH, 2)
                    90 -> calendar.add(Calendar.MONTH, 3)
                    120 -> calendar.add(Calendar.MONTH, 4)
                    else -> calendar.add(Calendar.DATE, gracePeriod)
                }
                val graceExpirationDate = calendar.time

                val daysDifference =
                    (graceExpirationDate.time - timeService.getCurrent().timeInMillis) / 1000.0 / 60.0 / 60.0 / 24.0
                result.add(
                    "days_to_payback" to (DateUtils.getRelativeTimeSpanString(
                        graceExpirationDate.time,
                        timeService.getCurrent().timeInMillis,
                        if (daysDifference > 7) DateUtils.WEEK_IN_MILLIS else DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_ALL
                    )?.toString() ?: "")
                )

                result.add(
                    "grace_period_expiration_date" to
                            DateFormat.getDateInstance(DateFormat.SHORT).format(graceExpirationDate)
                )

                val incomeAfterStatement = database.accountDao.getIncomesBetween(
                    account.id,
                    statementDate,
                    timeService.getCurrent().time
                )
                val debt = statementBalance + incomeAfterStatement
                result.add("statement_debt" to currency.amountToText(debt))
            }
        }
    }
}
