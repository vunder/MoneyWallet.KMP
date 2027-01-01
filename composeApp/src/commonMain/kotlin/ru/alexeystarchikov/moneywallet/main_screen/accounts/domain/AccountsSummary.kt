package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Account

/**
 * Totals of the accounts tab in the main currency.
 * Like the dashboard total, counts closed accounts and skips the ones excluded from the balance.
 */
data class AccountsSummary(
    /** Sum of positive balances */
    val have: BigDecimal,
    /** Sum of negative balances, as a positive number */
    val owe: BigDecimal
) {
    val total: BigDecimal get() = have - owe

    companion object {
        fun of(accounts: List<Account>, rates: AccountRates): AccountsSummary {
            val (negative, positive) = accounts
                .filter { it.isConsiderBalance }
                .map { rates.convert(it) }
                .partition { it < BigDecimal.ZERO }
            return AccountsSummary(have = positive.sum(), owe = negative.sum().negate())
        }

        private fun List<BigDecimal>.sum() = fold(BigDecimal.ZERO) { acc, value -> acc + value }
    }
}
