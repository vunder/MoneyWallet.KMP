package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.accounts_closed_count
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountsListScreenUITest {

    private fun buildAccount(name: String, id: Uuid = Uuid.random(), isOpen: Boolean = true) = AccountRowUiModel(
        AccountUiModel.GenericAccountUiModel(
            id = id,
            name = name,
            type = AccountType.Cash,
            balance = AccountBalance.ZERO,
            isOpen = isOpen
        )
    )

    @Test
    fun showsAccountNamesWhenListIsNonEmpty() = runComposeUiTest {
        setContent {
            AccountsListScreen(
                accounts = persistentListOf(buildAccount("My Wallet"), buildAccount("Savings")),
                closedAccounts = persistentListOf(),
                isClosedExpanded = false,
                onClosedToggle = {},
                onClick = {},
                onLongClick = {}
            )
        }

        onNodeWithText("My Wallet").assertIsDisplayed()
        onNodeWithText("Savings").assertIsDisplayed()
    }

    @Test
    fun hidesClosedSectionWithoutClosedAccounts() = runComposeUiTest {
        var closedTitle = ""
        setContent {
            closedTitle = stringResource(Res.string.accounts_closed_count, 0)
            AccountsListScreen(
                accounts = persistentListOf(),
                closedAccounts = persistentListOf(),
                isClosedExpanded = false,
                onClosedToggle = {},
                onClick = {},
                onLongClick = {}
            )
        }

        onNodeWithText(closedTitle).assertDoesNotExist()
    }

    @Test
    fun showsClosedAccountsOnlyWhenTheirSectionIsExpanded() = runComposeUiTest {
        var closedTitle = ""
        var isExpanded by mutableStateOf(false)
        setContent {
            closedTitle = stringResource(Res.string.accounts_closed_count, 2)
            AccountsListScreen(
                accounts = persistentListOf(buildAccount("My Wallet")),
                closedAccounts = persistentListOf(
                    buildAccount("Old card", isOpen = false),
                    buildAccount("Old cash", isOpen = false)
                ),
                isClosedExpanded = isExpanded,
                onClosedToggle = { isExpanded = !isExpanded },
                onClick = {},
                onLongClick = {}
            )
        }
        onNodeWithText("Old card").assertDoesNotExist()

        onNodeWithText(closedTitle).performClick()
        onNodeWithText("Old card").assertIsDisplayed()
        onNodeWithText("Old cash").assertIsDisplayed()

        onNodeWithText(closedTitle).performClick()
        waitForIdle()
        onNodeWithText("Old card").assertDoesNotExist()
    }

    @Test
    fun callsClickAndLongClickWithTheAccount() = runComposeUiTest {
        val row = buildAccount("My Wallet")
        var clickedId: Uuid? = null
        var longClickedId: Uuid? = null
        setContent {
            AccountsListScreen(
                accounts = persistentListOf(row),
                closedAccounts = persistentListOf(),
                isClosedExpanded = false,
                onClosedToggle = {},
                onClick = { clickedId = it.id },
                onLongClick = { longClickedId = it.id }
            )
        }

        onNodeWithText("My Wallet").performClick()
        assertEquals(row.account.id, clickedId)

        onNodeWithText("My Wallet").performTouchInput { longClick() }
        assertEquals(row.account.id, longClickedId)
    }

    @Test
    fun passesLatestAccountModelToOnClickAfterUpdate() = runComposeUiTest {
        val row = buildAccount("My Wallet")
        var accounts by mutableStateOf<ImmutableList<AccountRowUiModel>>(persistentListOf(row))
        var clickedName: String? = null
        setContent {
            AccountsListScreen(
                accounts = accounts,
                closedAccounts = persistentListOf(),
                isClosedExpanded = false,
                onClosedToggle = {},
                onClick = { clickedName = it.name },
                onLongClick = {}
            )
        }

        accounts = persistentListOf(buildAccount("Renamed", id = row.account.id))
        waitForIdle()

        onNodeWithText("Renamed").performClick()
        assertEquals("Renamed", clickedName)
    }
}
