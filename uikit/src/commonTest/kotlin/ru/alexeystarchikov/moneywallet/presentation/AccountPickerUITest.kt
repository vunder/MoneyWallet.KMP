package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountPickerUITest {
    private val _cash = account("Cash", "$10")
    private val _card = account("Credit Card", "-$20", isNegative = true)

    @Test
    fun clickingAccountSelectsIt() = runComposeUiTest {
        var selected: Uuid? = null
        setContent {
            AppTheme { AccountPicker(persistentListOf(_cash, _card), onSelect = { selected = it }) }
        }

        onNodeWithText("$10").assertIsDisplayed()
        onNodeWithText("-$20").assertIsDisplayed()
        onNodeWithText("Credit Card").performClick()

        assertEquals(_card.id, selected)
    }

    @Test
    fun searchIgnoresCaseAndSurroundingSpaces() = runComposeUiTest {
        setContent {
            AppTheme { AccountPicker(persistentListOf(_cash, _card), onSelect = {}) }
        }

        onNode(hasSetTextAction()).performTextInput(" card ")

        onNodeWithText("Credit Card").assertIsDisplayed()
        onNodeWithText("Cash").assertDoesNotExist()
    }

    @Test
    fun opensScrolledToSelectedAccount() = runComposeUiTest {
        val accounts = List(100) { account("Account $it", "0") }
        setContent {
            AppTheme {
                AccountPicker(accounts.toImmutableList(), onSelect = {}, selectedId = accounts[80].id)
            }
        }

        onNodeWithText("Account 80").assertIsDisplayed()
    }

    @Test
    fun scrollsToSelectedAccountWhenAccountsLoadLater() = runComposeUiTest {
        val loaded = List(100) { account("Account $it", "0") }.toImmutableList()
        var accounts by mutableStateOf(persistentListOf<AccountPickerItem>())
        setContent {
            AppTheme { AccountPicker(accounts, onSelect = {}, selectedId = loaded[80].id) }
        }

        accounts = loaded

        onNodeWithText("Account 80").assertIsDisplayed()
    }

    private fun account(name: String, balance: String, isNegative: Boolean = false) =
        AccountPickerItem(Uuid.random(), name, balance, isNegative)
}
