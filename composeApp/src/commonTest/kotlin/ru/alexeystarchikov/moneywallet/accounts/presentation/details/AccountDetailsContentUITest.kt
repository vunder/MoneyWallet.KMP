package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.toggle
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountDetailsContentUITest {

    private val first = AccountTransactionUiModel.DataUiModel(id = Uuid.random(), memo = "First memo")
    private val second = AccountTransactionUiModel.DataUiModel(id = Uuid.random(), memo = "Second memo")

    @Composable
    private fun Content(
        items: List<AccountTransactionUiModel>,
        isSelected: (Uuid) -> Boolean = { false },
        onItemLongClick: (Uuid) -> Unit = {}
    ) {
        val transactions = remember { flowOf(PagingData.from(items)) }.collectAsLazyPagingItems()
        AccountDetailsContent(
            transactions = transactions,
            isSelected = isSelected,
            onItemClick = {},
            onItemLongClick = onItemLongClick,
            modifier = Modifier,
            listState = rememberLazyListState()
        )
    }

    @Test
    fun rendersSeparatorsAndTransactions() = runComposeUiTest {
        setContent {
            Content(listOf(AccountTransactionUiModel.SeparatorUiModel("Today"), first, second))
        }

        onNodeWithText("Today", substring = true).assertIsDisplayed()
        onNodeWithText("First memo").assertIsDisplayed()
        onNodeWithText("Second memo").assertIsDisplayed()
    }

    @Test
    fun marksOnlySelectedTransactionAsSelected() = runComposeUiTest {
        setContent {
            Content(listOf(first, second), isSelected = { it == first.id })
        }

        onNodeWithText("First memo").assertIsSelected()
        onNodeWithText("Second memo").assertIsNotSelected()
    }

    @Test
    fun longClickTogglesSelection() = runComposeUiTest {
        setContent {
            var selected by remember { mutableStateOf(emptySet<Uuid>()) }
            Content(
                listOf(first, second),
                isSelected = { it in selected },
                onItemLongClick = { selected = selected.toggle(it) }
            )
        }

        onNodeWithText("First memo").performTouchInput { longClick() }
        onNodeWithText("First memo").assertIsSelected()
        onNodeWithText("Second memo").assertIsNotSelected()

        onNodeWithText("First memo").performTouchInput { longClick() }
        onNodeWithText("First memo").assertIsNotSelected()
    }
}
