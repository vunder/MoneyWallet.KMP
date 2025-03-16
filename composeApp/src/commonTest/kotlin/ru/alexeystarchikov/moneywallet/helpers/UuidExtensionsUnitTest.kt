package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class UUIDHelperUnitTest {
    @Test
    fun `isEmpty should be true for empty guid`() {
        assertTrue(emptyGuid().isEmpty())
    }

    @Test
    fun `isEmpty should be false for guid`() {
        assertFalse(Uuid.new().isEmpty())
    }
}
