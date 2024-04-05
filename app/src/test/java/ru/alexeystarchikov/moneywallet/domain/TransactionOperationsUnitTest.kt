package ru.alexeystarchikov.moneywallet.domain

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class TransactionOperationsUnitTest {
    @Test
    fun `plus should include item`() {
        val value = TransactionOperations.Confirm + TransactionOperations.Duplicate
        Assertions.assertEquals(5, value.value)
    }

    @Test
    fun `minus should include item`() {
        val value = TransactionOperations(7) - TransactionOperations.Duplicate
        Assertions.assertEquals(3, value.value)
    }

    @Test
    fun `contains should return true`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        Assertions.assertTrue(
            set.contains(TransactionOperations.Duplicate),
            "Should contains value"
        )
        Assertions.assertTrue(
            set.contains(TransactionOperations.Duplicate.value),
            "Should contains integer equivalent"
        )
    }

    @Test
    fun `contains should return false`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        Assertions.assertFalse(
            set.contains(TransactionOperations.Schedule),
            "Should not contains value"
        )
        Assertions.assertFalse(
            set.contains(TransactionOperations.Schedule.value),
            "Should not contains integer equivalent"
        )
    }

    @Test
    fun `split should return set of items`() {
        val set =
            TransactionOperations.Confirm + TransactionOperations.Duplicate + TransactionOperations.ClearCategory

        Assertions.assertIterableEquals(
            listOf(TransactionOperations.Confirm, TransactionOperations.Duplicate, TransactionOperations.ClearCategory),
            set.split()
        )
    }
}
