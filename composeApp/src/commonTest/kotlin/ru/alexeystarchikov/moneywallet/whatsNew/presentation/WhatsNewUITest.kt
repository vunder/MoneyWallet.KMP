package ru.alexeystarchikov.moneywallet.whatsNew.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WhatsNewUITest {
    private val notes = listOf(VersionNotes("3.13", "New dashboard"), VersionNotes("3.12", "Excel import"))

    @Test
    fun `dialog shows every version and OK dismisses it`() = runComposeUiTest {
        var dismissed = 0
        setContent { WhatsNewDialog(notes = notes, onDismiss = { dismissed++ }) }

        listOf("3.13", "New dashboard", "3.12", "Excel import").forEach { onNodeWithText(it).assertExists() }
        onNodeWithTag("whats-new-ok").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun `history shows every version`() = runComposeUiTest {
        setContent { WhatsNewHistoryContent(notes = notes, onGoBack = {}) }

        listOf("3.13", "New dashboard", "3.12", "Excel import").forEach { onNodeWithText(it).assertExists() }
    }
}
