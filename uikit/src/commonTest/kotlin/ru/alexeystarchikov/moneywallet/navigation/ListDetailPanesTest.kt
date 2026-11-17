package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation3.scene.DialogSceneStrategy
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListDetailPanesTest {
    private val noPane = emptyMap<String, Any>()
    private val list = ListDetailPanes.listPane("prefs")
    private val detail = ListDetailPanes.detailPane("prefs")
    private val extra = ListDetailPanes.extraPane("prefs")

    @Test
    fun `detail on top of its list has a list pane`() {
        assertTrue(ListDetailPanes.hasListPane(listOf(noPane, list, detail)))
    }

    @Test
    fun `list alone has a list pane`() {
        assertTrue(ListDetailPanes.hasListPane(listOf(noPane, list)))
    }

    @Test
    fun `nested details and extra on top of the list have a list pane`() {
        assertTrue(ListDetailPanes.hasListPane(listOf(noPane, list, detail, detail, extra)))
    }

    @Test
    fun `detail opened without its list has no list pane`() {
        assertFalse(ListDetailPanes.hasListPane(listOf(noPane, detail)))
    }

    @Test
    fun `entry without a pane between list and detail hides the list`() {
        assertFalse(ListDetailPanes.hasListPane(listOf(list, noPane, detail)))
    }

    @Test
    fun `list of another scene does not count`() {
        val otherList = ListDetailPanes.listPane("reports")

        assertFalse(ListDetailPanes.hasListPane(listOf(noPane, otherList, detail)))
    }

    @Test
    fun `top entry without a pane has no list pane`() {
        val dialog = DialogSceneStrategy.dialog()

        assertFalse(ListDetailPanes.hasListPane(listOf(noPane, list, detail, dialog)))
    }

    @Test
    fun `list without a placeholder alone has no list pane`() {
        val list = ListDetailPanes.listPane("accounts", detailPlaceholder = null)

        assertFalse(ListDetailPanes.hasListPane(listOf(list)))
    }

    @Test
    fun `detail on top of a list without a placeholder has a list pane`() {
        val list = ListDetailPanes.listPane("accounts", detailPlaceholder = null)
        val detail = ListDetailPanes.detailPane("accounts")

        assertTrue(ListDetailPanes.hasListPane(listOf(list, detail)))
    }

    @Test
    fun `empty back stack has no list pane`() {
        assertFalse(ListDetailPanes.hasListPane(emptyList<Map<String, Any>>()))
    }
}
