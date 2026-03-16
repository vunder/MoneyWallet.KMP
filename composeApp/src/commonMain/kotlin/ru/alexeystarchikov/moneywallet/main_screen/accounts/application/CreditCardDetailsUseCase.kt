package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService

class CreditCardDetailsUseCase(
    database: IMoneyWalletDatabase,
    private val timeService: TimeService,
    platform: Platform,
    transactionPreferences: TransactionPreferenceAccessor
) : DefaultAccountDetailsUseCase(database, platform, transactionPreferences) {
    override suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
        val confirmedBalance = database.accountDao.getConfirmedBalance(account.id).first()
        result.add(
            "confirmed_balance" to confirmedBalance.formatWith(
                platform,
                currency,
                preserveDecimals
            )
        )

        val creditLimit = AccountHelper.getValue(
            account.additionalInfo,
            Account.CREDIT_LIMIT_INFO,
            BigDecimal.ZERO
        )
        if (creditLimit != BigDecimal.ZERO)
            result.add(
                "credit_limit" to creditLimit.formatWith(
                    platform,
                    currency,
                    preserveDecimals
                )
            )

        val gracePeriod = AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD, 0)
        val gracePeriodDay =
            AccountHelper.getValue(account.additionalInfo, Account.GRACE_PERIOD_DAY, 1)
        if (gracePeriod > 0 && gracePeriodDay > 0) {
            result.add("grace_period" to gracePeriod.toString())

            // Statement date
            var calendar = timeService.getLocalDate()
            // If current day is before statement - going month back
            if (calendar.day < gracePeriodDay)
                calendar = calendar.minus(1, DateTimeUnit.MONTH)
            calendar = LocalDate(calendar.year, calendar.month, gracePeriodDay)
            val statementDate = calendar
            result.add(
                "statement_date" to statementDate.toString()
            )
            val statementBalance = database.accountDao
                .getBalanceBeforeDate(account.id, statementDate.atTime(0, 0))
            // If statement balance is negative - there is credit debt
            if (statementBalance < BigDecimal.ZERO) {
                result.add(
                    "statement_date_balance" to statementBalance.formatWith(
                        platform,
                        currency,
                        preserveDecimals
                    )
                )
                // Grace period expiration date
                calendar = when (gracePeriod) {
                    30 -> calendar.plus(1, DateTimeUnit.MONTH)
                    60 -> calendar.plus(2, DateTimeUnit.MONTH)
                    90 -> calendar.plus(3, DateTimeUnit.MONTH)
                    120 -> calendar.plus(4, DateTimeUnit.MONTH)
                    else -> calendar.plus(gracePeriod, DateTimeUnit.DAY)
                }
                val graceExpirationDate = calendar

                result.add("days_to_payback" to timeService.timeAgo(graceExpirationDate))
                result.add("grace_period_expiration_date" to graceExpirationDate.toString())

                val incomeAfterStatement = database.accountDao.getIncomesBetween(
                    account.id,
                    statementDate.atTime(0, 0),
                    timeService.getLocalDateTime()
                )
                val debt = statementBalance + incomeAfterStatement
                result.add(
                    "statement_debt" to debt.formatWith(
                        platform,
                        currency,
                        preserveDecimals
                    )
                )
            }
        }
    }
}
