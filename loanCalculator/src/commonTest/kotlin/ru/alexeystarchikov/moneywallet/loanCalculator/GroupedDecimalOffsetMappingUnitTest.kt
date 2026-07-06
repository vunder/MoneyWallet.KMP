package ru.alexeystarchikov.moneywallet.loan_calculator

import ru.alexeystarchikov.moneywallet.loanCalculator.GroupedDecimalOffsetMapping
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedDecimalOffsetMappingUnitTest {
    private lateinit var sut: GroupedDecimalOffsetMapping

    @Test
    fun `originalToTransformed should process integer 1_000_000`() {
        sut = GroupedDecimalOffsetMapping("1000000", "1 000 000", '.')
        mapOf(
            0 to 0,
            1 to 1,
            2 to 3,
            3 to 4,
            4 to 5,
            5 to 7,
            6 to 8,
            7 to 9,
        ).forEach { (value, expected) ->
            val result = sut.originalToTransformed(value)

            assertEquals(expected, result)
        }
    }

    @Test
    fun `transformedToOriginal should process integer 1_000_000`() {
        sut = GroupedDecimalOffsetMapping("1000000", "1 000 000", '.')
        mapOf(
            0 to 0,
            1 to 1,
            3 to 2,
            4 to 3,
            5 to 4,
            7 to 5,
            8 to 6,
            9 to 7,
        ).forEach { (value, expected) ->
            val result = sut.transformedToOriginal(value)

            assertEquals(expected, result)
        }
    }


    @Test
    fun `originalToTransformed should process decimal 1000000_123`() {
        sut = GroupedDecimalOffsetMapping("1000000.123", "1 000 000.123", '.')
        mapOf(
            0 to 0,
            1 to 1,
            2 to 3,
            3 to 4,
            4 to 5,
            5 to 7,
            6 to 8,
            7 to 9,
            8 to 10,//decimal separator
            9 to 11,
            10 to 12,
            11 to 13
        ).forEach { (value, expected) ->
            val result = sut.originalToTransformed(value)

            assertEquals(expected, result)
        }
    }

    @Test
    fun `transformedToOriginal should process decimal 1000000_123`() {
        sut = GroupedDecimalOffsetMapping("1000000.123", "1 000 000.123", '.')
        mapOf(
            0 to 0,
            1 to 1,
            3 to 2,
            4 to 3,
            5 to 4,
            7 to 5,
            8 to 6,
            9 to 7,
            10 to 8,//decimal separator
            11 to 9,
            12 to 10,
            13 to 11
        ).forEach { (value, expected) ->
            val result = sut.transformedToOriginal(value)

            assertEquals(expected, result)
        }
    }
}