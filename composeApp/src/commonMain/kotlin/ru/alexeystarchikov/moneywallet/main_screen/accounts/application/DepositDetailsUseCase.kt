package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.math.pow

class DepositDetailsUseCase(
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
        val tiers = InterestTiers.fromAdditionalInfo(account.additionalInfo)
        if (startDate < endDate && tiers.hasInterest) {
            result.add("interest_rate" to tiers.formatRates())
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
            val rate = tiers.effectiveRateFor(balance) ?: 0.0
            val factor = BigDecimal.fromDouble(1 + rate / 12.0 / 100.0).pow(months)
            val interest = balance.multiply(factor).subtract(balance)

            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2)) {
                result.add(
                    "possible_interest" to interest.formatWith(
                        platform,
                        currency,
                        preserveDecimals
                    )
                )
                result.add(
                    "interest_after" to timeService.timeAgo(endDate)
                )
            }
        }
    }
}
