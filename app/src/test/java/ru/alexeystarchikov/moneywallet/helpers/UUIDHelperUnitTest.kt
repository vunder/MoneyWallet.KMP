package ru.alexeystarchikov.moneywallet.helpers

import com.benasher44.uuid.Uuid
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class UUIDHelperUnitTest {
    @Test
    fun `isEmpty should be true for empty guid`() {
        Assertions.assertTrue(emptyGuid().isEmpty())
    }

    @Test
    fun `isEmpty should be false for guid`() {
        Assertions.assertFalse(Uuid.randomUUID().isEmpty())
    }
}
