package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_save
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class EditReceiverDialogUITest {
    private val mall = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Mall")
    private val cafe = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Cafe", "Mall:Cafe", mall.id, 1)

    /** Opens the parent list, showing [current], picks [selected] (null is the empty item) and saves */
    private fun checkParent(initial: Uuid?, current: String?, selected: String?, expected: Uuid?) = runComposeUiTest {
        var result: Uuid? = Uuid.random()
        var save = ""
        var empty = ""
        setContent {
            save = stringResource(Res.string.dialog_save)
            empty = stringResource(Res.string.EmptyText)
            EditReceiverDialog(
                initialName = "Shop",
                initialDescription = "",
                parentId = initial,
                possibleParents = listOf(mall, cafe),
                onConfirm = { _, _, parentId -> result = parentId },
                onDismiss = {}
            )
        }
        waitForIdle()
        onNodeWithText(current ?: empty).performClick()
        onNodeWithText(selected ?: empty).performClick()
        onNodeWithText(save).performClick()
        waitForIdle()
        assertEquals(expected, result)
    }

    @Test
    fun parentCanBeChosen() = checkParent(initial = null, current = null, selected = "Cafe", expected = cafe.id)

    @Test
    fun parentCanBeCleared() = checkParent(initial = cafe.id, current = "Mall:Cafe", selected = null, expected = null)
}
