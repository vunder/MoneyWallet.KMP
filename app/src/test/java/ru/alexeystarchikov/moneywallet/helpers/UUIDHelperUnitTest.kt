package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import java.util.*

class UUIDHelperUnitTest {
    @Test
    fun `isEmpty should be true for empty guid`() {
        Assertions.assertTrue(emptyGuid().isEmpty())
    }

    @Test
    fun `isEmpty should be false for guid`() {
        Assertions.assertFalse(UUID.randomUUID().isEmpty())
    }
}
