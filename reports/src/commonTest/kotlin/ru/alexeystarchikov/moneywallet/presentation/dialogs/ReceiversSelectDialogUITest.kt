package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.dao.pojo.ReceiverWithLevel
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class ReceiversSelectDialogUITest {
    private val mall = receiver("Mall")
    private val cafe = receiver("Cafe", mall)
    private val terrace = receiver("Terrace", cafe)
    private val shop = receiver("Shop", mall)
    private val zoo = receiver("Zoo")
    private val receivers = listOf(mall, cafe, terrace, shop, zoo)

    private var confirmed: Pair<List<Uuid>?, Boolean>? = null
    private var ok = ""

    private fun receiver(name: String, parent: ReceiverWithLevel? = null) = ReceiverWithLevel(
        id = Uuid.random(),
        name = name,
        fullName = listOfNotNull(parent?.fullName, name).joinToString(":"),
        parentId = parent?.id,
        level = parent?.let { it.level + 1 } ?: 0
    )

    private fun checkDialog(selected: List<ReceiverWithLevel>?, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            ok = stringResource(Res.string.dialog_ok)
            ReceiversSelectDialog(
                title = "Receivers",
                receivers = receivers.toImmutableList(),
                selected = selected?.map { it.id }?.toImmutableList(),
                canHasEmptyReceiver = false,
                includeEmptyReceiver = false,
                onDismiss = {},
                onConfirm = { confirmed = it }
            )
        }
        waitForIdle()
        block()
    }

    private fun ComposeUiTest.assertConfirmed(vararg expected: ReceiverWithLevel) {
        onNodeWithText(ok).performClick()
        waitForIdle()
        assertEquals(expected.map { it.id }.toSet(), confirmed?.first?.toSet())
    }

    @Test
    fun childrenAreIndentedUnderTheirParent() = checkDialog(emptyList()) {
        val lefts = listOf("Mall", "Cafe", "Terrace").map {
            onNodeWithText(it, useUnmergedTree = true).getUnclippedBoundsInRoot().left
        }
        assertTrue(lefts[0] < lefts[1] && lefts[1] < lefts[2], "Not indented: $lefts")
    }

    @Test
    fun checkingParentChecksAllDescendants() = checkDialog(emptyList()) {
        onNodeWithText("Mall").performClick()
        for (name in listOf("Mall", "Cafe", "Terrace", "Shop"))
            onNodeWithText(name).assertIsSelected()
        onNodeWithText("Zoo").assertIsNotSelected()
        assertConfirmed(mall, cafe, terrace, shop)
    }

    @Test
    fun uncheckingParentUnchecksAllDescendants() = checkDialog(null) {
        onNodeWithText("Mall").performClick()
        assertConfirmed(zoo)
    }

    @Test
    fun singleChildCanBeChanged() = checkDialog(listOf(mall, cafe, terrace, shop)) {
        onNodeWithText("Shop").performClick()
        onNodeWithText("Mall").assertIsSelected()
        assertConfirmed(mall, cafe, terrace)
    }

    @Test
    fun searchKeepsParentsOfMatchingChild() = checkDialog(emptyList()) {
        onNode(hasSetTextAction()).performTextInput("terr")
        waitForIdle()
        for (name in listOf("Mall", "Cafe", "Terrace"))
            onNodeWithText(name).assertIsDisplayed()
        onNodeWithText("Shop").assertDoesNotExist()
        onNodeWithText("Zoo").assertDoesNotExist()
    }

    @Test
    fun searchByParentShowsItsChildren() = checkDialog(emptyList()) {
        onNode(hasSetTextAction()).performTextInput("mall")
        waitForIdle()
        onNodeWithText("Shop").assertIsDisplayed()
        onNodeWithText("Zoo").assertDoesNotExist()
    }
}
