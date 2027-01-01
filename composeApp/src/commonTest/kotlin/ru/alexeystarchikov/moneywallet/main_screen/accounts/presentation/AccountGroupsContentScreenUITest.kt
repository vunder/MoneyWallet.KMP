package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_actions
import moneywallet.composeapp.generated.resources.account_group_view_accounts
import moneywallet.composeapp.generated.resources.account_group_view_groups
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountGroupsContentScreenUITest {
    private val group = AccountGroupUiModel(
        id = Uuid.random(),
        name = "Everyday",
        balance = AccountBalance(BigDecimal.fromInt(100), "$100"),
        accounts = persistentListOf(
            AccountRowUiModel(
                AccountUiModel.GenericAccountUiModel(
                    id = Uuid.random(), name = "My Wallet", type = AccountType.Cash, balance = AccountBalance.ZERO
                )
            )
        )
    )

    @Test
    fun collapsesAndExpandsTheGroup() = runComposeUiTest {
        var isExpanded by mutableStateOf(true)
        setContent {
            AccountGroupsContentScreen(
                groups = persistentListOf(group),
                isExpanded = { isExpanded },
                onToggle = { isExpanded = !isExpanded },
                onEditClick = {},
                onDeleteClick = {},
                onAccountClick = {},
                onAccountLongClick = {}
            )
        }
        onNodeWithText("My Wallet").assertIsDisplayed()

        onNodeWithText("Everyday").performClick()
        waitForIdle()
        onNodeWithText("My Wallet").assertDoesNotExist()
        onNodeWithText("$100", substring = true).assertIsDisplayed()

        onNodeWithText("Everyday").performClick()
        onNodeWithText("My Wallet").assertIsDisplayed()
    }

    @Test
    fun editsAndDeletesFromTheGroupMenu() = runComposeUiTest {
        var menu = ""
        var edit = ""
        var delete = ""
        var edited: Uuid? = null
        var deleted: AccountGroupUiModel? = null
        setContent {
            menu = stringResource(Res.string.account_group_actions)
            edit = stringResource(Res.string.budget_edit)
            delete = stringResource(Res.string.budget_delete)
            AccountGroupsContentScreen(
                groups = persistentListOf(group),
                isExpanded = { true },
                onToggle = {},
                onEditClick = { edited = it },
                onDeleteClick = { deleted = it },
                onAccountClick = {},
                onAccountLongClick = {}
            )
        }
        onNodeWithText(edit).assertDoesNotExist()

        onNodeWithContentDescription(menu).performClick()
        onNodeWithText(edit).performClick()
        assertEquals(group.id, edited)
        assertNull(deleted)

        onNodeWithContentDescription(menu).performClick()
        onNodeWithText(delete).performClick()
        assertEquals(group, deleted)
    }

    @Test
    fun headerSwitchesBetweenAccountsAndGroups() = runComposeUiTest {
        var all = ""
        var groups = ""
        var isGroups by mutableStateOf(false)
        setContent {
            all = stringResource(Res.string.account_group_view_accounts)
            groups = stringResource(Res.string.account_group_view_groups)
            AccountsHeader(previewAccountsSummary, isGroups, onGroupsChange = { isGroups = it })
        }
        onNodeWithText("$30,369.52").assertIsDisplayed()
        onNodeWithText("$30,816.70").assertIsDisplayed()
        onNodeWithText("$447.18").assertIsDisplayed()
        onNodeWithText(all).assertIsSelected()

        onNodeWithText(groups).performClick()
        onNodeWithText(groups).assertIsSelected()
        assertEquals(true, isGroups)
    }
}
