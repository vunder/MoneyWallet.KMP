package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ReorderItemsDialogUITest {
    private var confirmed: List<String>? = null
    private var ok = ""

    private fun checkDialog(groupOf: (String) -> String?, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            ok = stringResource(Res.string.dialog_ok)
            ReorderItemsDialog(
                items = listOf("Grocery", "Cafe", "Transport", "Insurance").map { it to it }.toImmutableList(),
                onDismiss = {},
                onConfirm = { confirmed = it },
                groupOf = groupOf
            )
        }
        waitForIdle()
        block()
    }

    /** Drags the item at [from] over the item called [target] */
    private fun ComposeUiTest.drag(from: Int, item: String, target: String) {
        val distance = onNodeWithText(target).getUnclippedBoundsInRoot().top - onNodeWithText(item).getUnclippedBoundsInRoot().top
        onAllNodesWithTag("reorder-handle", useUnmergedTree = true)[from].performTouchInput {
            down(center)
            repeat(20) { moveBy(Offset(0f, distance.toPx() / 18), delayMillis = 32) }
            up()
        }
        waitForIdle()
    }

    private val byPeriod = { item: String -> if (item == "Grocery" || item == "Cafe") "This month" else "This year" }

    @Test
    fun itemIsMovedInsideItsGroup() = checkDialog(byPeriod) {
        onNodeWithText("This month").assertIsDisplayed()
        onNodeWithText("This year").assertIsDisplayed()

        drag(0, "Grocery", "Cafe")
        onNodeWithText(ok).performClick()

        assertEquals(listOf("Cafe", "Grocery", "Transport", "Insurance"), confirmed)
    }

    @Test
    fun itemIsNotMovedToAnotherGroup() = checkDialog(byPeriod) {
        drag(1, "Cafe", "Insurance")
        onNodeWithText(ok).performClick()

        assertEquals(listOf("Grocery", "Cafe", "Transport", "Insurance"), confirmed)
    }

    @Test
    fun itemIsMovedAnywhereWithoutGroups() = checkDialog({ null }) {
        drag(1, "Cafe", "Transport")
        onNodeWithText(ok).performClick()

        assertEquals(listOf("Grocery", "Transport", "Cafe", "Insurance"), confirmed)
    }
}
