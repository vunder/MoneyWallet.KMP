package ru.alexeystarchikov.moneywallet.domain

import kotlin.test.*

class TransactionOperationsUnitTest {
    @Test
    fun `plus should include item`() {
        val value = TransactionOperations.Confirm + TransactionOperations.Duplicate
        assertEquals(5, value.value)
    }

    @Test
    fun `minus should include item`() {
        val value = TransactionOperations(7) - TransactionOperations.Duplicate
        assertEquals(3, value.value)
    }

    @Test
    fun `contains should return true`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        assertTrue(
            set.contains(TransactionOperations.Duplicate),
            "Should contains value"
        )
        assertTrue(
            set.contains(TransactionOperations.Duplicate.value),
            "Should contains integer equivalent"
        )
    }

    @Test
    fun `contains should return false`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        assertFalse(
            set.contains(TransactionOperations.Schedule),
            "Should not contains value"
        )
        assertFalse(
            set.contains(TransactionOperations.Schedule.value),
            "Should not contains integer equivalent"
        )
    }

    @Test
    fun `split should return set of items`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        assertEquals(
            listOf(TransactionOperations.Confirm, TransactionOperations.Duplicate, TransactionOperations.ClearCategory),
            set.split()
        )
    }
}
