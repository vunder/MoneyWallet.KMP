package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_long_title
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_short_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TransactionEditFormUITest {
    private val date = "29.05.2024"
    private var shortTitleLabel = ""
    private var longTitleLabel = ""
    private var numberLabel = ""
    private var memoLabel = ""
    private var categoryLabel = ""

    private fun transactionMode() = EditFormMode.Transaction(
        isRecurring = false,
        date = mutableStateOf(TransactionDate.Unknown.copy(dateText = date, timeText = "18:55")),
        onDateClick = {},
        onTimeClick = {},
        canChangeUseLocation = mutableStateOf(false),
        useLocation = mutableStateOf(false),
        onUseLocationChange = {},
        numberText = mutableStateOf(""),
        onNumberChange = {},
        onGenerateNumber = {}
    )

    private fun shortcutMode(onShortTitleChange: (String) -> Unit = {}) = EditFormMode.Shortcut(
        shortTitle = mutableStateOf(""),
        onShortTitleChange = onShortTitleChange,
        longTitle = mutableStateOf(""),
        onLongTitleChange = {}
    )

    private fun ComposeUiTest.showForm(mode: EditFormMode) = setContent {
        shortTitleLabel = stringResource(Res.string.prefs_shortcuts_edit_short_title)
        longTitleLabel = stringResource(Res.string.prefs_shortcuts_edit_long_title)
        numberLabel = stringResource(Res.string.NumberText)
        memoLabel = stringResource(Res.string.MemoText)
        categoryLabel = stringResource(Res.string.CategoryText)

        TransactionEditForm(
            mode = mode,
            fieldsOrder = listOf("DatePicker", "CategorySelect", "MemoEdit", "NumberEdit"),
            amountText = mutableStateOf("$1"),
            onAmountChangeRequest = {},
            categoryText = mutableStateOf("Food"),
            onCategoryChangeRequest = {},
            onCategoryClear = {},
            receiverText = mutableStateOf(null),
            onReceiverChangeRequest = {},
            onReceiverClear = {},
            accountNameText = "Cash",
            accountBalanceText = "$2",
            onAccountChangeRequest = {},
            confirmedValue = mutableStateOf(false),
            onConfirmedChange = {},
            memoText = mutableStateOf(""),
            onMemoChange = {},
            projectText = mutableStateOf(null),
            onProjectChangeRequest = {},
            onProjectClear = {},
            contactText = mutableStateOf(""),
            onContactChange = {},
            contactSuggestions = mutableStateOf(persistentListOf()),
            onGetContactSuggestions = {},
            tags = persistentListOf(),
            allTags = persistentListOf(),
            onAddTag = {},
            onRemoveTag = {}
        )
    }

    @Test
    fun shortcutModeShowsTitlesAndHidesTransactionOnlyFields() = runComposeUiTest {
        showForm(shortcutMode())
        waitForIdle()

        onNodeWithText(shortTitleLabel).assertExists()
        onNodeWithText(longTitleLabel).assertExists()
        onNodeWithText(categoryLabel).assertExists()
        onNodeWithText("Food").assertExists()
        onNodeWithText(memoLabel).assertExists()
        onAllNodesWithText(date).assertCountEquals(0)
        onAllNodesWithText(numberLabel).assertCountEquals(0)
    }

    @Test
    fun transactionModeShowsDateAndNumberAndHidesTitles() = runComposeUiTest {
        showForm(transactionMode())
        waitForIdle()

        onNodeWithText(date).assertExists()
        onNodeWithText(numberLabel).assertExists()
        onNodeWithText("Food").assertExists()
        onNodeWithText(memoLabel).assertExists()
        onAllNodesWithText(shortTitleLabel).assertCountEquals(0)
        onAllNodesWithText(longTitleLabel).assertCountEquals(0)
    }

    @Test
    fun typingShortTitleReportsTheNewText() = runComposeUiTest {
        var typed = ""
        showForm(shortcutMode(onShortTitleChange = { typed = it }))
        waitForIdle()

        onNodeWithText(shortTitleLabel).performTextInput("Coffee")

        assertEquals("Coffee", typed)
    }
}
