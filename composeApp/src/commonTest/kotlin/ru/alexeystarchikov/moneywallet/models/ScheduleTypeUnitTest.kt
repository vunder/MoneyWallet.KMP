package ru.alexeystarchikov.moneywallet.models

import kotlin.test.*

class ScheduleTypeUnitTest {
    @Test
    fun `hasPeriod should return true`() {
        listOf(
            ScheduleType.EveryNDays,
            ScheduleType.EveryNWeeks,
            ScheduleType.EveryNMonths
        ).forEach {
            assertTrue(it.hasPeriod())
        }
    }

    @Test
    fun `hasPeriod should return false`() {
        (ScheduleType.entries - listOf(
            ScheduleType.EveryNDays,
            ScheduleType.EveryNWeeks,
            ScheduleType.EveryNMonths
        )).forEach {
            assertFalse(it.hasPeriod())
        }
    }

    @Test
    fun `isRepeatable should have false for Once`() {
        assertFalse(ScheduleType.Once.isRepeatable())
    }

    @Test
    fun `isRepeatable should have true for all values, except Once`() {
        (ScheduleType.entries - ScheduleType.Once).forEach {
            assertTrue(it.isRepeatable())
        }
    }

    @Test
    fun `fromInt should resolve values`() {
        ScheduleType.entries.forEach {
            assertEquals(it, ScheduleType.fromInt(it.getInt()))
        }
    }
}