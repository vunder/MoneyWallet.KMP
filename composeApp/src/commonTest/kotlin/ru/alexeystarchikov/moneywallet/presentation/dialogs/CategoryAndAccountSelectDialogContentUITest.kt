package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_transfer
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class CategoryAndAccountSelectDialogContentUITest {
    private val _food = category("Food")
    private val _cash = account("Cash", "$10")
    private val _card = account("Credit Card", "-$20", isNegative = true)

    @Test
    fun opensScrolledToSelectedCategory() = runComposeUiTest {
        val categories = List(100) { category("Category $it") }
        setContent {
            AppTheme {
                CategoryAndAccountSelectDialogContent(
                    topCategories = persistentListOf(_food),
                    categories = categories.toImmutableList(),
                    onFilterChange = {},
                    onCategorySelect = {},
                    selectedCategory = categories[80].id
                )
            }
        }

        onNodeWithText("Category 80").assertIsDisplayed()
    }

    @Test
    fun opensScrolledToSelectedAccountBelowCategories() = runComposeUiTest {
        val accounts = List(100) { account("Account $it", "$$it") }
        setContent {
            AppTheme {
                CategoryAndAccountSelectDialogContent(
                    topCategories = persistentListOf(_food),
                    categories = List(50) { category("Category $it") }.toImmutableList(),
                    onFilterChange = {},
                    onCategorySelect = {},
                    accounts = accounts.toImmutableList(),
                    selectedAccount = accounts[80].id
                )
            }
        }

        onNodeWithText("$80").assertIsDisplayed()
    }

    @Test
    fun showsAccountsAsTransfersTogetherWithCategories() = runComposeUiTest {
        val transferToCard = getString(Res.string.category_transfer, "Credit Card")
        var selected: Uuid? = null
        setContent {
            AppTheme {
                CategoryAndAccountSelectDialogContent(
                    categories = persistentListOf(_food),
                    onFilterChange = {},
                    onCategorySelect = {},
                    accounts = persistentListOf(_cash, _card),
                    onAccountSelect = { selected = it }
                )
            }
        }

        onNodeWithText("Food").assertIsDisplayed()
        onNodeWithText("-$20").assertIsDisplayed()
        onNodeWithText(transferToCard).performClick()

        assertEquals(_card.id, selected)
    }

    @Test
    fun searchFiltersAccountsIgnoringCaseAndSurroundingSpaces() = runComposeUiTest {
        setContent {
            AppTheme {
                CategoryAndAccountSelectDialogContent(
                    categories = persistentListOf(_food),
                    onFilterChange = {},
                    onCategorySelect = {},
                    accounts = persistentListOf(_cash, _card)
                )
            }
        }

        onNode(hasSetTextAction()).performTextInput(" card ")

        onNodeWithText("-$20").assertIsDisplayed()
        onNodeWithText("$10").assertDoesNotExist()
    }

    private fun category(name: String) =
        CategoryUiModel.ExpenseCategoryUiModel(Uuid.random(), name, "", "")

    private fun account(name: String, balance: String, isNegative: Boolean = false) =
        AccountPickerItem(Uuid.random(), name, balance, isNegative)
}
