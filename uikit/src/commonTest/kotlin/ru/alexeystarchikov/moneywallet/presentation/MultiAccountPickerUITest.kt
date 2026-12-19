package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.runBlocking
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.account_picker_check_all
import moneywallet.uikit.generated.resources.account_picker_uncheck_all
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class MultiAccountPickerUITest {

    private val a = AccountPickerItem(Uuid.random(), "Alpha", "$10", false)
    private val b = AccountPickerItem(Uuid.random(), "Beta", "-$20", true)
    private val all = persistentListOf(a, b)

    @Test
    fun selectionIsControlledByCaller() = runComposeUiTest {
        val checkAll = runBlocking { getString(Res.string.account_picker_check_all) }
        val uncheckAll = runBlocking { getString(Res.string.account_picker_uncheck_all) }
        var selected by mutableStateOf(setOf(b.id))
        setContent {
            MultiAccountPicker(all, selected, { selected = it })
        }

        onNodeWithText("Beta").assertIsSelected().performClick()
        assertEquals(emptySet(), selected)

        onNodeWithText(checkAll).performClick()
        assertEquals(setOf(a.id, b.id), selected)

        onNodeWithText(uncheckAll).performClick()
        assertEquals(emptySet(), selected)

        onNodeWithText("Alpha").performClick()
        assertEquals(setOf(a.id), selected)
    }
}
