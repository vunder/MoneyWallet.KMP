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
}
