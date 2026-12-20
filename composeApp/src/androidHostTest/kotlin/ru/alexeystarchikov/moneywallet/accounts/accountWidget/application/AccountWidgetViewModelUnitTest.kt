package ru.alexeystarchikov.moneywallet.accounts.accountWidget.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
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
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class AccountWidgetViewModelUnitTest {
    private val crown = Currency(id = Uuid.random(), suffix = "Kč")
    private val cash = account("Cash")
    private val card = account("Card")
    private val closed = account("Closed", isOpen = false)
    private val withoutCurrency = account("No currency", currencyId = Uuid.random())

    private fun account(name: String, isOpen: Boolean = true, currencyId: Uuid = crown.id) = Account(
        id = Uuid.random(),
        name = name,
        isOpen = isOpen,
        currencyId = currencyId,
        balance = BigDecimal.ZERO
    )

    private fun viewModel(
        showClosed: Boolean = false,
        order: List<Uuid> = emptyList()
    ): AccountWidgetViewModel {
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { all } returns flowOf(listOf(cash, card, closed, withoutCurrency))
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { observeAll } returns flowOf(listOf(crown))
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns currencyRepoMock
        }
        val appPreferencesMock = mock<ApplicationPreferenceAccessor> {
            every { showClosedAccountsFlow } returns flowOf(showClosed)
            every { accountsOrderFlow } returns flowOf(order)
        }
        val transactionPreferencesMock = mock<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        return AccountWidgetViewModel(
            databaseMock,
            appPreferencesMock,
            transactionPreferencesMock,
            mock(MockMode.autofill)
        )
    }

    @Test
    fun `accounts should include closed ones only when they are shown`() = runTest {
        assertEquals(
            listOf("Cash", "Card"),
            viewModel(showClosed = false).accounts.first().map { it.name }
        )

        val items = viewModel(showClosed = true).accounts.first()

        assertEquals(listOf("Cash", "Card", "Closed"), items.map { it.name })
        assertEquals(listOf(false, false, true), items.map { it.isClosed })
    }

    @Test
    fun `accounts should follow saved order`() = runTest {
        val sut = viewModel(order = listOf(card.id, cash.id))

        assertEquals(listOf("Card", "Cash"), sut.accounts.first().map { it.name })
    }

    @Test
    fun `should find account with its currency`() = runTest {
        val sut = viewModel()

        assertEquals(card to crown, sut.getAccountWithCurrency(card.id))
        assertNull(sut.getAccountWithCurrency(withoutCurrency.id))
        assertNull(sut.getAccountWithCurrency(Uuid.random()))
    }
}
