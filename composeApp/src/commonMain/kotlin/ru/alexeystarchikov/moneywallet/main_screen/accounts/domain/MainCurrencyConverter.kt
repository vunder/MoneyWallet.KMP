package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

/** Converts account balances to the [mainCurrency]; [format] formats an amount in it */
class MainCurrencyConverter(
    private val mainCurrency: Currency,
    rates: List<CurrencyRate>,
    private val format: (BigDecimal) -> String
) {
    private val rates = rates.associate { it.parentCurrencyId to it.rate }

    private fun isMain(account: Account) = account.currencyId == mainCurrency.id

    fun canConvert(account: Account): Boolean = isMain(account) || rates[account.currencyId] != null

    /** Balance in the main currency; a currency without a rate counts as 1:1 */
    fun convert(account: Account): BigDecimal =
        (account.balance ?: BigDecimal.ZERO)
            .multiply(BigDecimal.fromDouble(rates[account.currencyId] ?: 1.0))

    /** Formatted balance in the main currency; null when the account is already in it or the rate is unknown */
    fun approximateBalance(account: Account): String? =
        if (!isMain(account) && canConvert(account)) format(convert(account)) else null

    fun toBalance(value: BigDecimal) = AccountBalance(value, format(value))
}
