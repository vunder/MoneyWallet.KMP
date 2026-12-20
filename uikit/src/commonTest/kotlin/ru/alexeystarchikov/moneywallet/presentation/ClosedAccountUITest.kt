package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class ClosedAccountUITest {
    private val open = AccountPickerItem(Uuid.random(), "Wallet A", "$100", false)
    private val closed = AccountPickerItem(Uuid.random(), "Wallet B", "$200", false, isClosed = true)
    private val accounts = persistentListOf(open, closed)

    @Test
    fun closedAccountIsDimmedInSinglePicker() =
        assertClosedIsDimmed { AccountPicker(accounts, onSelect = {}) }

    @Test
    fun closedAccountIsDimmedInMultiPicker() =
        assertClosedIsDimmed { MultiAccountPickerDialog("Title", accounts, emptyList(), {}, {}) }

    private fun assertClosedIsDimmed(content: @Composable () -> Unit) = runComposeUiTest {
        setContent { AppTheme { content() } }

        assertTrue(textAlpha(closed.name) < textAlpha(open.name), "name")
        assertTrue(textAlpha(closed.balance) < textAlpha(open.balance), "balance")
    }

    private fun ComposeUiTest.textAlpha(text: String): Float {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().layoutInput.style.color.alpha
    }
}
