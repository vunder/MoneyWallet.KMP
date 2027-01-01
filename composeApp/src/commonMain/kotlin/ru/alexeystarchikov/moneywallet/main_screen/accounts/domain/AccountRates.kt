package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.uuid.Uuid

/** Converts account balances to the main currency */
class AccountRates(rates: List<CurrencyRate>) {
    private val rates = rates.associate { it.parentCurrencyId to it.rate }

    fun isKnown(currencyId: Uuid): Boolean = rates[currencyId] != null

    /** Balance in the main currency; a currency without a rate counts as 1:1 */
    fun convert(account: Account): BigDecimal =
        (account.balance ?: BigDecimal.ZERO)
            .multiply(BigDecimal.fromDouble(rates[account.currencyId] ?: 1.0))
}
