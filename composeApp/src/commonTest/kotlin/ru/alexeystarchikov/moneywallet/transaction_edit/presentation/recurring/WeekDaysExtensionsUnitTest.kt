package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import kotlin.test.Test
import kotlin.test.assertEquals

class WeekDaysExtensionsUnitTest {
    @Test
    fun `weekDaysToIsoNumber with Monday`() {
        val weekNames = listOf("mo", "tu", "we", "th", "fr", "sa", "su")
        val result = weekNames.weekDaysToIsoNumber(1)

        assertEquals(
            mapOf(
                1 to "mo",
                2 to "tu",
                3 to "we",
                4 to "th",
                5 to "fr",
                6 to "sa",
                0 to "su",
            ),
            result
        )
    }

    @Test
    fun `weekDaysToIsoNumber with Saturday`() {
        val weekNames = listOf("mo", "tu", "we", "th", "fr", "sa", "su")
        val result = weekNames.weekDaysToIsoNumber(7)

        assertEquals(
            mapOf(
                0 to "su",
                1 to "mo",
                2 to "tu",
                3 to "we",
                4 to "th",
                5 to "fr",
                6 to "sa",
            ),
            result
        )
    }
}