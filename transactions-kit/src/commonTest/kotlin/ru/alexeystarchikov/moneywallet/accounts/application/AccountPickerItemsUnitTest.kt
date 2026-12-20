package ru.alexeystarchikov.moneywallet.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.getPlatform
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class AccountPickerItemsUnitTest {
    private val _crown = Currency(id = Uuid.random(), suffix = "Kč", digits = 0)
    private val _euro = Currency(id = Uuid.random(), suffix = "€", digits = 0)
    private val _cash = account("Cash", _crown, 10)
    private val _closedCard = account("Card", _euro, -20, isOpen = false)

    @Test
    fun `should give every account its balance in own currency`() = runTest {
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(listOf(_cash, _closedCard))
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { observeAll } returns flowOf(listOf(_crown, _euro))
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns currencyRepoMock
        }

        val items = databaseMock.observeAccountPickerItems(getPlatform(), flowOf(false)).first()

        assertEquals(listOf(_cash.id, _closedCard.id), items.map { it.id })
        assertEquals(listOf("Cash", "Card"), items.map { it.name })
        assertEquals(listOf(false, true), items.map { it.isNegativeBalance })
        assertEquals(listOf(false, true), items.map { it.isClosed })
        assertContains(items[0].balance, "10")
        assertContains(items[0].balance, "Kč")
        assertContains(items[1].balance, "20")
        assertContains(items[1].balance, "€")
    }

    private fun account(name: String, currency: Currency, balance: Int, isOpen: Boolean = true) =
        Account(
            id = Uuid.random(),
            name = name,
            currencyId = currency.id,
            isOpen = isOpen,
            balance = BigDecimal.fromInt(balance)
        )
}
