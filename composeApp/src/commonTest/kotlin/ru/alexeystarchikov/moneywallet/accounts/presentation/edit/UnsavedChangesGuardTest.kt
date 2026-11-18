package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnsavedChangesGuardTest {
    private val guard = UnsavedChangesGuard()
    private val calls = mutableListOf<String>()

    @Test
    fun `without changes the action runs at once`() {
        guard.runOrAsk({ calls += "action" })

        assertEquals(listOf("action"), calls)
        assertNull(guard.pending)
    }

    @Test
    fun `with changes the action waits for confirmation`() {
        guard.hasChanges = true

        guard.runOrAsk({ calls += "action" })

        assertTrue(calls.isEmpty())
        assertNotNull(guard.pending)
    }

    @Test
    fun `confirming runs the action and clears the changes`() {
        guard.hasChanges = true
        guard.runOrAsk({ calls += "action" })

        guard.confirm()

        assertEquals(listOf("action"), calls)
        assertNull(guard.pending)
        assertFalse(guard.hasChanges)
    }

    @Test
    fun `dismissing runs the cancel callback and keeps the changes`() {
        guard.hasChanges = true
        guard.runOrAsk({ calls += "action" }, onCancel = { calls += "cancel" })

        guard.dismiss()

        assertEquals(listOf("cancel"), calls)
        assertNull(guard.pending)
        assertTrue(guard.hasChanges)
    }

    @Test
    fun `reset forgets changes and the pending action`() {
        guard.hasChanges = true
        guard.runOrAsk({ calls += "action" })

        guard.reset()

        assertFalse(guard.hasChanges)
        assertNull(guard.pending)
        assertTrue(calls.isEmpty())
    }
}
