package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class AccountsSummaryUnitTest {
    private val main = Uuid.random()
    private val euro = Uuid.random()
    private val converter = MainCurrencyConverter(
        mainCurrency = Currency(id = main, isMain = true),
        rates = listOf(CurrencyRate(parentCurrencyId = euro, rate = 2.0)),
        format = { it.toStringExpanded() }
    )

    private fun account(balance: Int, currencyId: Uuid = main) =
        Account(id = Uuid.random(), currencyId = currencyId, balance = BigDecimal.fromInt(balance))

    private fun check(have: Double, owe: Double, total: Double, vararg accounts: Account) {
        val summary = AccountsSummary.of(accounts.toList(), converter)
        assertEquals(have, summary.have.doubleValue(false))
        assertEquals(owe, summary.owe.doubleValue(false))
        assertEquals(total, summary.total.doubleValue(false))
    }

    @Test
    fun noAccounts() = check(have = 0.0, owe = 0.0, total = 0.0)

    @Test
    fun splitsPositiveAndNegativeBalances() =
        check(have = 130.0, owe = 50.0, total = 80.0, account(100), account(30), account(-50))

    @Test
    fun convertsToTheMainCurrency() =
        check(have = 120.0, owe = 20.0, total = 100.0, account(100), account(10, euro), account(-10, euro))

    @Test
    fun skipsAccountsExcludedFromTheBalance() =
        check(have = 100.0, owe = 0.0, total = 100.0, account(100), account(-7).copy(isConsiderBalance = false))

    @Test
    fun countsClosedAccountsLikeTheDashboardTotal() =
        check(have = 105.0, owe = 0.0, total = 105.0, account(100), account(5).copy(isOpen = false))

    @Test
    fun accountWithoutBalanceCountsAsZero() =
        check(have = 1.0, owe = 0.0, total = 1.0, account(1), Account(id = Uuid.random(), currencyId = main))

    @Test
    fun skipsCurrenciesWithoutARateLikeTheDashboardTotal() =
        check(have = 1.0, owe = 0.0, total = 1.0, account(1), account(500, Uuid.random()))
}
