package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
    fun marksTheOpenAccountAsSelected() = runComposeUiTest {
        setContent {
            AccountGroupsContentScreen(
                groups = persistentListOf(group),
                isExpanded = { true },
                onToggle = {},
                onEditClick = {},
                onDeleteClick = {},
                onAccountClick = {},
                onAccountLongClick = {},
                openAccountId = group.accounts.first().account.id
            )
        }
        onNodeWithText("My Wallet").assertIsSelected()
    }

    @Test
    fun amountsMoveUnderTheNamesOnlyInTheNarrowestList() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        setContent {
            Box(Modifier.requiredWidth(width)) {
                AccountGroupsContentScreen(
                    groups = persistentListOf(group),
                    isExpanded = { true },
                    onToggle = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onAccountClick = {},
                    onAccountLongClick = {}
                )
            }
        }
        fun isAmountUnder(name: String, amount: String): Boolean {
            waitForIdle()
            fun bounds(text: String) = onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
            return bounds(amount).top >= bounds(name).bottom
        }
        val accountAmount = group.accounts.first().account.balance.text
        assertFalse(isAmountUnder("Everyday", "$100"))
        assertFalse(isAmountUnder("My Wallet", accountAmount))

        width = 264.dp
        assertTrue(isAmountUnder("Everyday", "$100"))
        assertTrue(isAmountUnder("My Wallet", accountAmount))
    }

    @Test
    fun rightClickOpensTheAccountActions() = runComposeUiTest {
        var delete = ""
        var deleted: Uuid? = null
        setContent {
            delete = stringResource(Res.string.budget_delete)
            AccountGroupsContentScreen(
                groups = persistentListOf(group),
                isExpanded = { true },
                onToggle = {},
                onEditClick = {},
                onDeleteClick = {},
                onAccountClick = {},
                onAccountLongClick = {},
                actions = AccountActions(onProjection = {}, onDetails = {}, onEdit = {}, onDelete = { deleted = it.id })
            )
        }
        onNodeWithText("My Wallet").performMouseInput { rightClick() }
        onNodeWithText(delete).performClick()
        assertEquals(group.accounts.first().account.id, deleted)
    }

    @Test
    fun narrowListHasOneColumn() = runComposeUiTest {
        setContent { Groups(width = 600.dp) }

        val lefts = listOf("A", "B", "C", "D").map { onNodeWithText(it).getUnclippedBoundsInRoot().left }
        assertEquals(1, lefts.distinct().size)
    }

    @Test
    fun wideListAlternatesGroupsBetweenTwoColumnsWithoutGaps() = runComposeUiTest {
        setContent { Groups(width = 800.dp) }

        fun bounds(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot()
        assertEquals(bounds("A").top, bounds("B").top)
        assertEquals(bounds("A").left, bounds("C").left)
        assertEquals(bounds("B").left, bounds("D").left)
        assertTrue(bounds("B").left > bounds("A").right)
        // B has one account and A has three: D goes right under B
        assertEquals(CardSpacing, bounds("D").top - bounds("B1").bottom)
        assertTrue(bounds("C").top > bounds("A3").top)
    }

    @Test
    fun collapsingKeepsGroupsInTheirColumns() = runComposeUiTest {
        var collapsed by mutableStateOf(emptySet<String>())
        setContent { Groups(width = 800.dp, collapsed = collapsed) }
        fun lefts() = listOf("A", "B", "C", "D").map { onNodeWithText(it).getUnclippedBoundsInRoot().left }
        val before = lefts()

        listOf(setOf("A"), setOf("A", "C"), setOf("B"), setOf("A", "B", "C", "D"), emptySet()).forEach {
            collapsed = it
            waitForIdle()
            assertEquals(before, lefts())
        }
    }

    /** Group A has three accounts, the others have one */
    @Composable
    private fun Groups(width: Dp, collapsed: Set<String> = emptySet()) {
        val groups = remember {
            listOf("A" to 3, "B" to 1, "C" to 1, "D" to 1).map { (name, count) ->
                AccountGroupUiModel(
                    id = Uuid.random(),
                    name = name,
                    balance = AccountBalance.ZERO,
                    accounts = List(count) {
                        AccountRowUiModel(
                            AccountUiModel.GenericAccountUiModel(
                                id = Uuid.random(),
                                name = "$name${it + 1}",
                                type = AccountType.Cash,
                                balance = AccountBalance.ZERO
                            )
                        )
                    }.toImmutableList()
                )
            }.toImmutableList()
        }
        Box(Modifier.requiredWidth(width)) {
            AccountGroupsContentScreen(
                groups = groups,
                isExpanded = { id -> groups.first { it.id == id }.name !in collapsed },
                onToggle = {},
                onEditClick = {},
                onDeleteClick = {},
                onAccountClick = {},
                onAccountLongClick = {}
            )
        }
    }

    @Test
    fun totalsMoveUnderTheBalanceWhenTheyDoNotFitBesideIt() = runComposeUiTest {
        var width by mutableStateOf(400.dp)
        setContent {
            Box(Modifier.requiredWidth(width)) {
                AccountsHeader(previewAccountsSummary, isGroups = false, onGroupsChange = {})
            }
        }
        fun bounds(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot()
        assertTrue(bounds("$30,816.70").top < bounds("$30,369.52").bottom)

        width = 232.dp
        waitForIdle()
        assertTrue(bounds("$30,816.70").top >= bounds("$30,369.52").bottom)
    }

    @Test
    fun toggleIsBesideTheTotalsOnlyInAWideHeader() = runComposeUiTest {
        var width by mutableStateOf(400.dp)
        var all = ""
        setContent {
            all = stringResource(Res.string.account_group_view_accounts)
            Box(Modifier.requiredWidth(width)) {
                AccountsHeader(previewAccountsSummary, isGroups = false, onGroupsChange = {})
            }
        }
        fun bounds(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot()
        assertTrue(bounds(all).top > bounds("$30,369.52").bottom)

        width = 640.dp
        waitForIdle()
        assertTrue(bounds(all).top < bounds("$30,369.52").bottom)
        assertTrue(bounds(all).left > bounds("$447.18").right)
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
