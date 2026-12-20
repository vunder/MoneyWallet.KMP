package ru.alexeystarchikov.moneywallet.accounts_list_widget.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsListWidgetViewModelUnitTest {
    private val cash = account("Cash")
    private val card = account("Card")
    private val closed = account("Closed", isOpen = false)

    private fun account(name: String, isOpen: Boolean = true) =
        Account(id = Uuid.random(), name = name, isOpen = isOpen, balance = BigDecimal.ZERO)

    private fun viewModel(order: List<Uuid> = emptyList()): AccountsListWidgetViewModel {
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { all } returns flowOf(listOf(cash, card, closed))
        }
        val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
            every { mainCurrency() } returns flowOf(Currency.UNKNOWN)
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }
        val preferencesMock = mock<ApplicationPreferenceAccessor> {
            every { showClosedAccountsFlow } returns flowOf(false)
            every { accountsOrderFlow } returns flowOf(order)
        }
        val factory = object : AccountUiModelFactory {
            override suspend fun create(account: Account, currency: Currency) =
                AccountUiModel.GenericAccountUiModel(
                    id = account.id,
                    name = account.name,
                    type = account.type,
                    balance = AccountBalance(BigDecimal.ZERO, "0")
                )
        }
        return AccountsListWidgetViewModel(databaseMock, preferencesMock, factory)
    }

    @Test
    fun `accounts should include closed ones only when selected`() = runTest {
        val sut = viewModel()
        assertEquals(listOf("Cash", "Card"), sut.accounts.first().map { it.name })

        sut.setSelectedItems(listOf(closed.id))

        assertEquals(listOf("Cash", "Card", "Closed"), sut.accounts.first().map { it.name })
    }

    @Test
    fun `accounts should follow saved order`() = runTest {
        val sut = viewModel(order = listOf(card.id, cash.id))

        assertEquals(listOf("Card", "Cash"), sut.accounts.first().map { it.name })
    }
}
