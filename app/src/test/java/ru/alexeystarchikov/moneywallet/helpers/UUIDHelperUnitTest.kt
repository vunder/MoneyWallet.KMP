package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class UUIDHelperUnitTest {
    @Test
    fun `isEmpty should be true for empty guid`() {
        Assertions.assertTrue(emptyGuid().isEmpty())
    }

    @Test
    fun `isEmpty should be false for guid`() {
        Assertions.assertFalse(Uuid.random().isEmpty())
    }
}
