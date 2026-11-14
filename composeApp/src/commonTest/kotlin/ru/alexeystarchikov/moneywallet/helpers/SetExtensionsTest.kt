package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class SetExtensionsTest {

    private val first = Uuid.random()
    private val second = Uuid.random()

    @Test
    fun toggleAddsMissingItem() {
        assertEquals(setOf(first, second), setOf(first).toggle(second))
    }

    @Test
    fun toggleRemovesPresentItem() {
        assertEquals(setOf(second), setOf(first, second).toggle(first))
    }

    @Test
    fun toggleOnEmptySetAddsItem() {
        assertEquals(setOf(first), emptySet<Uuid>().toggle(first))
    }
}
