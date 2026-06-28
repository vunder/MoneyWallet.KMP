package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SyncPeriodUnitTest {
    @Test
    fun `value should be stable for each entry`() {
        assertEquals(
            mapOf(
                SyncPeriod.HalfHour to -1,
                SyncPeriod.Hour to 0,
                SyncPeriod.TwoHours to 1,
                SyncPeriod.FourHours to 2,
                SyncPeriod.EightHours to 3
            ),
            SyncPeriod.entries.associateWith { it.value }
        )
    }

    @Test
    fun `toHours should return expected hour count`() {
        assertEquals(
            mapOf(
                SyncPeriod.HalfHour to 0.5,
                SyncPeriod.Hour to 1.0,
                SyncPeriod.TwoHours to 2.0,
                SyncPeriod.FourHours to 4.0,
                SyncPeriod.EightHours to 8.0
            ),
            SyncPeriod.entries.associateWith { it.toHours() }
        )
    }
}
