package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountsListScreenUITest {

    private fun buildAccount(name: String, id: Uuid = Uuid.random()) = AccountUiModel.GenericAccountUiModel(
        id = id,
        name = name,
        type = AccountType.Cash,
        balance = AccountBalance.ZERO,
        isOpen = true
    )

    @Test
    fun showsAccountNamesWhenListIsNonEmpty() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                AccountsListScreen(
                    accounts = persistentListOf(buildAccount("My Wallet"), buildAccount("Savings")),
                    onAdd = {},
                    onClick = {},
                    onLongClick = {}
                )
            }
        }

        onNodeWithText("My Wallet").assertIsDisplayed()
        onNodeWithText("Savings").assertIsDisplayed()
    }

    @Test
    fun doesNotShowAccountNamesWhenListIsEmpty() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                AccountsListScreen(
                    accounts = persistentListOf(),
                    onAdd = {},
                    onClick = {},
                    onLongClick = {}
                )
            }
        }

        onNodeWithText("My Wallet").assertDoesNotExist()
    }

    @Test
    fun callsOnClickWhenAccountTapped() = runComposeUiTest {
        val account = buildAccount("My Wallet")
        var clickedId: Uuid? = null

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                AccountsListScreen(
                    accounts = persistentListOf(account),
                    onAdd = {},
                    onClick = { clickedId = it.id },
                    onLongClick = {}
                )
            }
        }

        onNodeWithText("My Wallet").performClick()
        assertEquals(account.id, clickedId)
    }

    @Test
    fun passesLatestAccountModelToOnClickAfterUpdate() = runComposeUiTest {
        val account = buildAccount("My Wallet")
        var accounts by mutableStateOf<ImmutableList<AccountUiModel>>(persistentListOf(account))
        var clickedName: String? = null

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                AccountsListScreen(
                    accounts = accounts,
                    onAdd = {},
                    onClick = { clickedName = it.name },
                    onLongClick = {}
                )
            }
        }

        accounts = persistentListOf(buildAccount("Renamed", id = account.id))
        waitForIdle()

        onNodeWithText("Renamed").performClick()
        assertEquals("Renamed", clickedName)
    }
}
