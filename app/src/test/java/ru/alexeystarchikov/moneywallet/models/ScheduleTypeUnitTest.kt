package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.FieldSource
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.params.provider.ValueSources

class ScheduleTypeUnitTest {
    @ParameterizedTest
    @EnumSource(value = ScheduleType::class, names = ["EveryNDays", "EveryNWeeks", "EveryNMonths"])
    fun `hasPeriod should return true`(value: ScheduleType) {
        Assertions.assertTrue(value.hasPeriod())
    }

    @ParameterizedTest
    @EnumSource(
        value = ScheduleType::class,
        names = ["EveryNDays", "EveryNWeeks", "EveryNMonths"],
        mode = EnumSource.Mode.EXCLUDE
    )
    fun `hasPeriod should return false`(value: ScheduleType) {
        Assertions.assertFalse(value.hasPeriod())
    }

    @Test
    fun `isRepeatable should have false for Once`() {
        Assertions.assertFalse(ScheduleType.Once.isRepeatable())
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleType::class, names = ["Once"], mode = EnumSource.Mode.EXCLUDE)
    fun `isRepeatable should have true for all values, except Once`(value: ScheduleType) {
        Assertions.assertTrue(value.isRepeatable())
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleType::class)
    fun `fromInt should resolve values`(value: ScheduleType) {
        Assertions.assertEquals(value, ScheduleType.fromInt(value.getInt()))
    }
}