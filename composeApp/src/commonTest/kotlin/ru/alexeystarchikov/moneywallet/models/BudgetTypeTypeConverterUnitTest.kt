package ru.alexeystarchikov.moneywallet.models

import kotlin.test.Test
import kotlin.test.assertEquals

class BudgetTypeTypeConverterUnitTest {
    @Test
    fun `should convert known values`() {
        BudgetType.entries.forEach {
            assertEquals(it, BudgetTypeTypeConverter.toEnum(BudgetTypeTypeConverter.toInt(it)))
        }
    }

    @Test
    fun `should not fail on unknown value`() {
        assertEquals(BudgetType.Monthly, BudgetTypeTypeConverter.toEnum(100))
    }
}
