package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test
import java.util.*

class UUIDHelperUnitTest {
    @Test
    fun `isEmpty should be true for empty guid`() {
        Assert.assertTrue(emptyGuid().isEmpty())
    }

    @Test
    fun `isEmpty should be false for guid`() {
        Assert.assertFalse(UUID.randomUUID().isEmpty())
    }
}
