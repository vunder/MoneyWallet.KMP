package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.pow

class BankAccountDetailsUseCase(
    database: IMoneyWalletDatabase,
    private val getAccountInterestInfoUseCase: GetAccountInterestInfoUseCase,
    private val calculateInterestUseCase: CalculateInterestUseCase,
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

        val tiers = InterestTiers.fromAdditionalInfo(account.additionalInfo)
        if (tiers.hasInterest) {
            result.add("interest_rate" to tiers.formatRates())

            val interestPayDay: Int?
            val lastDayOfMonth: Boolean?
            val currentDate = timeService.getLocalDate()
            val daysInMonth = currentDate.daysInMonth()
            getAccountInterestInfoUseCase(account.id).apply {
                lastDayOfMonth = this.lastDayOfMonth
                interestPayDay = if (lastDayOfMonth == true)
                    daysInMonth
                else
                    this@apply.day
            }
            var startDate = LocalDate(
                currentDate.year,
                currentDate.month,
                interestPayDay?.coerceAtMost(daysInMonth) ?: 1
            )
            val endDate: LocalDate
            if (startDate == currentDate) {
                endDate = startDate.plus(1, DateTimeUnit.DAY)
                startDate =
                    if (lastDayOfMonth == true)
                        LocalDate(currentDate.year, currentDate.month, 1)
                    else
                        endDate.minus(1, DateTimeUnit.MONTH)
            } else if (startDate > currentDate) {
                endDate = startDate.plus(1, DateTimeUnit.DAY)
                startDate = endDate.minus(1, DateTimeUnit.MONTH)
            } else {
                if (interestPayDay != null)
                    startDate = startDate.plus(1, DateTimeUnit.DAY)
                endDate = startDate.plus(1, DateTimeUnit.MONTH)
            }

            val interest = calculateInterestUseCase(
                account.id,
                tiers,
                startDate,
                endDate
            ).interest
            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2))
                result.add(
                    "bank_account_interest" to interest.formatWith(
                        platform,
                        currency,
                        preserveDecimals
                    )
                )

            val incomeTax = AccountHelper.getValue(account.additionalInfo, Account.INCOME_TAX, 0.0)
            if (incomeTax.absoluteValue > 1e-6) {
                result.add("interest_rate_tax" to "$incomeTax%")

                val tax = interest * BigDecimal.fromDouble(incomeTax / 100.0)
                if (tax.abs().toDouble() > 1e-6)
                    result.add(
                        "bank_account_interest_tax" to tax.formatWith(
                            platform,
                            currency,
                            preserveDecimals
                        )
                    )
            }

            if (interestPayDay != null) {
                result.add("interest_pay_day" to interestPayDay.toString())
            }
        }
    }
}
