package ru.alexeystarchikov.moneywallet.reports.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

class LineChartYRangeUnitTest {
    @Test
    fun positiveValuesStartAtZero() = assertEquals(0f..105f, lineChartYRange(listOf(10f, 100f)))

    @Test
    fun negativeValuesEndAtZero() = assertEquals(-105f..0f, lineChartYRange(listOf(-100f, -10f)))

    @Test
    fun mixedSignsKeepBothSides() = assertEquals(-55f..55f, lineChartYRange(listOf(-50f, 50f)))

    @Test
    fun singleNegativeValue() = assertEquals(-21f..0f, lineChartYRange(listOf(-20f)))

    @Test
    fun allZeroGivesUnitRange() = assertEquals(0f..1f, lineChartYRange(listOf(0f, 0f)))

    @Test
    fun emptyGivesUnitRange() = assertEquals(0f..1f, lineChartYRange(emptyList()))
}
