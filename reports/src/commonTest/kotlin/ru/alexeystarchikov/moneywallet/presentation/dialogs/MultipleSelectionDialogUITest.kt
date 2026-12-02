package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.runBlocking
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.dialog_ok
import moneywallet.reports.generated.resources.report_settings_check_all
import moneywallet.reports.generated.resources.report_settings_uncheck_all
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class MultipleSelectionDialogUITest {

    private val a = Uuid.random() to "Alpha"
    private val b = Uuid.random() to "Beta"
    private val c = Uuid.random() to "Gamma"
    private val all = listOf(a, b, c)

    private val ok = runBlocking { getString(Res.string.dialog_ok) }
    private val checkAll = runBlocking { getString(Res.string.report_settings_check_all) }
    private val uncheckAll = runBlocking { getString(Res.string.report_settings_uncheck_all) }

    @Test
    fun uncheckingItemConfirmsRemainingIdsInOrder() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultipleSelectionDialog("Title", all, all.map { it.first }, {}, { confirmed = it })
        }

        onNodeWithText("Beta").performClick()
        onNodeWithText("Beta").assertIsNotSelected()
        onNodeWithText("Alpha").assertIsSelected()
        onNodeWithText(ok).performClick()

        assertEquals(listOf(a.first, c.first), confirmed)
    }

    @Test
    fun recheckedItemIsAppendedToSelection() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultipleSelectionDialog("Title", all, listOf(a.first, b.first), {}, { confirmed = it })
        }

        onNodeWithText("Alpha").performClick()
        onNodeWithText("Alpha").performClick()
        onNodeWithText(ok).performClick()

        assertEquals(listOf(b.first, a.first), confirmed)
    }

    @Test
    fun checkAllConfirmsNull() = runComposeUiTest {
        var confirmed: List<Uuid>? = emptyList()
        setContent {
            MultipleSelectionDialog("Title", all, listOf(a.first), {}, { confirmed = it })
        }

        onNodeWithText(uncheckAll).performClick()
        onNodeWithText(checkAll).performClick()
        onNodeWithText(ok).performClick()

        assertNull(confirmed)
    }
}
