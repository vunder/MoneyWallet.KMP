package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_actions
import moneywallet.composeapp.generated.resources.accounts_closed_count
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
                onLongClick = { longClickedId = it.id },
                actions = actions()
            )
        }

        onNodeWithText("My Wallet").performClick()
        assertEquals(row.account.id, clickedId)

        onNodeWithText("My Wallet").performTouchInput { longClick() }
        assertEquals(row.account.id, longClickedId)
    }

    @Test
    fun marksOnlyTheOpenAccountAsSelected() = runComposeUiTest {
        val open = buildAccount("My Wallet")
        setContent {
            AccountsListScreen(
                accounts = persistentListOf(open, buildAccount("Savings")),
                closedAccounts = persistentListOf(),
                isClosedExpanded = false,
                onClosedToggle = {},
                onClick = {},
                onLongClick = {},
                openAccountId = open.account.id
            )
        }

        onNodeWithText("My Wallet").assertIsSelected()
        onNodeWithText("Savings").assert(isSelected().not())
    }

    @Test
    fun listTakesTheFullWidth() = runComposeUiTest {
        var width by mutableStateOf(1000.dp)
        var closedTitle = ""
        setContent {
            closedTitle = stringResource(Res.string.accounts_closed_count, 1)
            Box(Modifier.requiredWidth(width).testTag("list")) {
                AccountsListScreen(
                    accounts = persistentListOf(buildAccount("My Wallet")),
                    closedAccounts = persistentListOf(buildAccount("Old card", isOpen = false)),
                    isClosedExpanded = false,
                    onClosedToggle = {},
                    onClick = {},
                    onLongClick = {},
                    header = { Box(Modifier.fillMaxWidth().height(10.dp).testTag("header")) }
                )
            }
        }

        fun check(expectedWidth: Dp) {
            waitForIdle()
            val list = onNodeWithTag("list").getUnclippedBoundsInRoot()
            listOf(onNodeWithTag("header"), onNodeWithText("My Wallet"), onNodeWithText(closedTitle)).forEach {
                val bounds = it.getUnclippedBoundsInRoot()
                assertEquals(expectedWidth, bounds.right - bounds.left)
                assertEquals(bounds.left - list.left, list.right - bounds.right)
            }
        }
        check(1000.dp - 32.dp)
        width = 400.dp
        check(400.dp - 32.dp)
    }

    @Test
    fun onlyLargeAmountsGoUnderTheNameInAWiderListPane() = runComposeUiTest {
        fun account(name: String, amount: String) = AccountRowUiModel(
            AccountUiModel.GenericAccountUiModel(
                id = Uuid.random(),
                name = name,
                type = AccountType.Cash,
                balance = AccountBalance(BigDecimal.ONE, amount)
            )
        )
        setContent {
            // The list pane of a 1280 dp window without the navigation rail
            Box(Modifier.requiredWidth(324.dp)) {
                AccountsListScreen(
                    accounts = persistentListOf(
                        account("Wallet", "$250"),
                        account("Savings for a new house", "12 345 678,90 Kč")
                    ),
                    closedAccounts = persistentListOf(),
                    isClosedExpanded = false,
                    onClosedToggle = {},
                    onClick = {},
                    onLongClick = {}
                )
            }
        }
        fun bounds(text: String) = onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(bounds("$250").left >= bounds("Wallet").right)
        assertTrue(bounds("12 345 678,90 Kč").top >= bounds("Savings for a new house").bottom)
    }

    @Test
    fun rightClickOpensTheAccountActions() = runComposeUiTest {
        var clicks = 0
        var deleted: Uuid? = null
        var delete = ""
        val row = buildAccount("My Wallet")
        setContent {
            delete = stringResource(Res.string.budget_delete)
            MouseList(row, onClick = { clicks++ }, actions = actions(onDelete = { deleted = it.id }))
        }

        onNodeWithText("My Wallet").performMouseInput { rightClick() }
        onNodeWithText(delete).performClick()
        waitForIdle()

        assertEquals(row.account.id, deleted)
        assertEquals(0, clicks)
        onNodeWithText(delete).assertDoesNotExist()
    }

    @Test
    fun hoverShowsTheMenuButtonWithoutMovingTheAmount() = runComposeUiTest {
        var edited: Uuid? = null
        var menu = ""
        var edit = ""
        val row = buildAccount("My Wallet")
        setContent {
            menu = stringResource(Res.string.account_actions)
            edit = stringResource(Res.string.budget_edit)
            MouseList(row, onClick = {}, actions = actions(onEdit = { edited = it.id }))
        }
        fun amount() = onNodeWithText(row.account.balance.text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val before = amount()
        onNodeWithContentDescription(menu).assertDoesNotExist()

        onNodeWithText("My Wallet").performMouseInput { moveTo(center) }
        waitForIdle()
        onNodeWithContentDescription(menu).assertIsDisplayed()
        assertEquals(before, amount())

        // A touch would end the hover and hide the button
        onNodeWithContentDescription(menu).performMouseInput { click() }
        onNodeWithText(edit).performClick()
        assertEquals(row.account.id, edited)
    }

    private fun actions(onEdit: (AccountUiModel) -> Unit = {}, onDelete: (AccountUiModel) -> Unit = {}) =
        AccountActions(onProjection = {}, onDetails = {}, onEdit = onEdit, onDelete = onDelete)

    @Composable
    private fun MouseList(row: AccountRowUiModel, onClick: () -> Unit, actions: AccountActions) = AccountsListScreen(
        accounts = persistentListOf(row),
        closedAccounts = persistentListOf(),
        isClosedExpanded = false,
        onClosedToggle = {},
        onClick = { onClick() },
        onLongClick = {},
        actions = actions
    )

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
