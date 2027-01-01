package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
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
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.UnsavedChangesGuard
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ProvideTestPlatformLocals
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountGroupEditScreenUITest {
    private val wallet = Account(id = Uuid.random(), name = "Wallet", balance = BigDecimal.ZERO)
    private val card = Account(id = Uuid.random(), name = "Card", balance = BigDecimal.ZERO)
    private val accounts = MutableStateFlow(listOf(wallet, card))
    private val group = MutableStateFlow<AccountGroupDetails?>(
        AccountGroupDetails().apply {
            accountsGroup = AccountsGroup(name = "My group")
            pairs = listOf(wallet, card).mapIndexed { index, account ->
                AccountGroupPair(accountId = account.id, accountGroupId = Uuid.random(), order = index)
            }
        }
    )
    private val guard = UnsavedChangesGuard()
    private var backCount = 0

    @Test
    fun reportsUnsavedChangesToTheGuard() = runComposeUiTest {
        val vm = createViewModel()
        setEditor(vm)
        waitForIdle()
        assertFalse(guard.hasChanges)

        vm.setName("Savings")
        waitForIdle()

        assertTrue(guard.hasChanges)
    }

    @Test
    fun closesWhenTheGroupIsDeleted() = runComposeUiTest {
        setEditor(createViewModel().apply { setGroupId(Uuid.random()) })
        waitUntil { nodeExists("My group") }

        group.value = null

        waitUntil { backCount > 0 }
        assertEquals(1, backCount)
    }

    @Test
    fun hidesAnAccountDeletedWhileTheEditorIsOpen() = runComposeUiTest {
        setEditor(createViewModel().apply { setGroupId(Uuid.random()) })
        waitUntil { nodeExists("Wallet") }

        accounts.value = listOf(card)

        waitUntil { !nodeExists("Wallet") }
        onNodeWithText("Card").assertIsDisplayed()
    }

    private fun ComposeUiTest.nodeExists(text: String) =
        onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun createViewModel(): AccountGroupEditViewModel {
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { getGroupDetails(any()) } returns group
            every { all } returns accounts
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns mock { every { observeAll } returns flowOf(emptyList()) }
        }
        val preferencesMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { showClosedAccountsFlow } returns flowOf(true)
        }
        val factoryMock = mock<AccountUiModelFactory> {
            everySuspend { create(any(), any()) } calls { (account: Account) ->
                AccountUiModel.GenericAccountUiModel(
                    account.id, account.name, AccountType.Cash, balance = AccountBalance.ZERO
                )
            }
        }
        return AccountGroupEditViewModel(databaseMock, SavedStateHandle(), preferencesMock, factoryMock)
    }

    private fun ComposeUiTest.setEditor(vm: AccountGroupEditViewModel) = setContent {
        ProvideTestPlatformLocals {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                AccountGroupEditScreen(viewModel = vm, unsavedChangesGuard = guard, onGoBack = { backCount++ })
            }
        }
    }
}
