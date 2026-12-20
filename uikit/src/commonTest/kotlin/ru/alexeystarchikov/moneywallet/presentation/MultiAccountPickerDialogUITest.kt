package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.runBlocking
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.account_picker_check_all
import moneywallet.uikit.generated.resources.account_picker_clear_search
import moneywallet.uikit.generated.resources.account_picker_ok
import moneywallet.uikit.generated.resources.account_picker_uncheck_all
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class MultiAccountPickerDialogUITest {

    private val a = AccountPickerItem(Uuid.random(), "Alpha", "$10", false)
    private val b = AccountPickerItem(Uuid.random(), "Beta", "-$20", true)
    private val c = AccountPickerItem(Uuid.random(), "Gamma", "$30", false)
    private val all = persistentListOf(a, b, c)

    private val ok = runBlocking { getString(Res.string.account_picker_ok) }
    private val checkAll = runBlocking { getString(Res.string.account_picker_check_all) }
    private val uncheckAll = runBlocking { getString(Res.string.account_picker_uncheck_all) }
    private val clearSearch = runBlocking { getString(Res.string.account_picker_clear_search) }

    @Test
    fun uncheckingItemConfirmsRemainingIdsInOrder() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultiAccountPickerDialog("Title", all, all.map { it.id }, {}, { confirmed = it })
        }

        onNodeWithText("Beta").performClick()
        onNodeWithText("Beta").assertIsNotSelected()
        onNodeWithText("Alpha").assertIsSelected()
        onNodeWithText(ok).performClick()

        assertEquals(listOf(a.id, c.id), confirmed)
    }

    @Test
    fun recheckedItemIsAppendedToSelection() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultiAccountPickerDialog("Title", all, listOf(a.id, b.id), {}, { confirmed = it })
        }

        onNodeWithText("Alpha").performClick()
        onNodeWithText("Alpha").performClick()
        onNodeWithText(ok).performClick()

        assertEquals(listOf(b.id, a.id), confirmed)
    }

    @Test
    fun checkAllConfirmsNull() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultiAccountPickerDialog("Title", all, listOf(a.id), {}, { confirmed = it })
        }

        onNodeWithText(uncheckAll).performClick()
        onNodeWithText(checkAll).performClick()
        onNodeWithText(ok).performClick()

        assertNull(confirmed)
    }

    @Test
    fun okIsDisabledWhenNothingIsSelected() = runComposeUiTest {
        setContent {
            MultiAccountPickerDialog("Title", all, all.map { it.id }, {}, {})
        }

        onNodeWithText(uncheckAll).performClick()

        onNodeWithText(ok).assertIsNotEnabled()
    }

    @Test
    fun deletedAccountDoesNotCountAsSelected() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        val deletedId = Uuid.random()
        setContent {
            MultiAccountPickerDialog("Title", all, listOf(a.id, b.id, deletedId), {}, { confirmed = it })
        }

        onNodeWithText(ok).performClick()

        assertEquals(listOf(a.id, b.id), confirmed)
    }

    @Test
    fun okIsDisabledWhenOnlyDeletedAccountsAreSelected() = runComposeUiTest {
        setContent {
            MultiAccountPickerDialog("Title", all, listOf(Uuid.random()), {}, {})
        }

        onNodeWithText(ok).assertIsNotEnabled()
    }

    @Test
    fun nothingCanBeConfirmedUntilAccountsAreLoaded() = runComposeUiTest {
        setContent {
            MultiAccountPickerDialog("Title", persistentListOf(), all.map { it.id }, {}, {})
        }

        onNodeWithText(checkAll).assertIsNotEnabled()
        onNodeWithText(ok).assertIsNotEnabled()
    }

    @Test
    fun clearingSearchShowsAllAccountsWithBalancesAgain() = runComposeUiTest {
        setContent {
            MultiAccountPickerDialog("Title", all, emptyList(), {}, {})
        }

        onNode(hasSetTextAction()).performTextInput(" beta ")
        onNodeWithText("-$20").assertIsDisplayed()
        onNodeWithText("$10").assertDoesNotExist()
        onNodeWithContentDescription(clearSearch).performClick()

        onNodeWithText("$10").assertIsDisplayed()
        onNodeWithContentDescription(clearSearch).assertDoesNotExist()
    }
}
