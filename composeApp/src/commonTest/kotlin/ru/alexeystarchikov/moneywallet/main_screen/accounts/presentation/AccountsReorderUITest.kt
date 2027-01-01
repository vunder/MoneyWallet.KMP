package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_list_reorder
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ProvideTestPlatformLocals
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountsReorderUITest {
    private val wallet = Account(id = Uuid.random(), name = "Wallet", balance = BigDecimal.ZERO)
    private val oldCard =
        Account(id = Uuid.random(), name = "Old card", balance = BigDecimal.ZERO, isOpen = false)
    private val savings = Account(id = Uuid.random(), name = "Savings", balance = BigDecimal.ZERO)
    private val order = MutableStateFlow<List<Uuid>>(emptyList())
    private var reorderTitle = ""
    private var okText = ""

    @Test
    fun listsClosedAccountsTooWhenAllAreShown() = runComposeUiTest {
        openReorder(showClosed = true)

        assertEquals(listOf(true, true, true), inDialog("Wallet", "Old card", "Savings"))

        onNodeWithText(okText).performClick()
        waitUntil { order.value.isNotEmpty() }
        assertEquals(listOf(wallet.id, oldCard.id, savings.id), order.value)
    }

    @Test
    fun listsOpenAccountsOnlyWhenClosedOnesHaveTheirOwnSection() = runComposeUiTest {
        openReorder(showClosed = false)

        assertEquals(listOf(true, false, true), inDialog("Wallet", "Old card", "Savings"))
    }

    private fun ComposeUiTest.inDialog(vararg names: String) = names.map {
        onAllNodes(hasText(it) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.openReorder(showClosed: Boolean) {
        val (viewModel, groupsViewModel) = createViewModels(showClosed)
        val actions = mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>()
        setContent {
            reorderTitle = stringResource(Res.string.account_list_reorder)
            okText = stringResource(Res.string.dialog_ok)
            ProvideTestPlatformLocals {
                Column {
                    actions[1]?.invoke(this)
                    AccountsAndGroupsScreen(
                        viewModel = viewModel,
                        groupsViewModel = groupsViewModel,
                        openAccountId = null,
                        additionalActions = actions,
                        onCloseMenu = {},
                        onAccountClick = {},
                        onAccountEdit = {},
                        onAccountProjection = {},
                        onAccountGroupEdit = {}
                    )
                }
            }
        }
        waitUntil { onAllNodes(hasText("Savings")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(reorderTitle).performClick()
        waitUntil { onAllNodesWithTag("reorder-handle", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun createViewModels(showClosed: Boolean): Pair<AccountListViewModel, AccountGroupListViewModel> {
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { all } returns flowOf(listOf(wallet, oldCard, savings))
            every { groupsWithDetails() } returns flowOf(emptyList())
        }
        val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
            every { observeAll() } returns flowOf(listOf(Currency(id = Uuid.random(), isMain = true)))
        }
        val currencyRateDaoMock = mock<CurrencyRateDao> {
            every { actualRates(any()) } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }
        val preferencesMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { showAccountGroupsFlow } returns flowOf(false)
            every { showClosedAccountsFlow } returns flowOf(showClosed)
            every { accountsOrderFlow } returns order
            everySuspend { setAccountsOrder(any()) } calls { (value: List<Uuid>) -> order.value = value }
        }
        val transactionPreferencesMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        val factoryMock = mock<AccountUiModelFactory> {
            everySuspend { create(any(), any()) } calls { (account: Account, _: Currency) ->
                AccountUiModel.GenericAccountUiModel(
                    id = account.id,
                    name = account.name,
                    type = AccountType.Cash,
                    balance = AccountBalance.ZERO,
                    isOpen = account.isOpen
                )
            }
        }
        val platformMock = mock<Platform> {
            every { formatNumber(any<Double>(), any()) } calls { (value: Double, _: Int?) -> value.toString() }
        }
        return AccountListViewModel(
            database = databaseMock,
            appPreferenceAccessor = preferencesMock,
            dashboardStorage = mock(MockMode.autofill),
            accountUiModelFactory = factoryMock,
            widgetHelper = mock(MockMode.autofill),
            backgroundWorkerHelper = mock(MockMode.autofill),
            platform = platformMock,
            transactionPreferences = transactionPreferencesMock
        ) to AccountGroupListViewModel(databaseMock, transactionPreferencesMock, factoryMock, platformMock)
    }
}
