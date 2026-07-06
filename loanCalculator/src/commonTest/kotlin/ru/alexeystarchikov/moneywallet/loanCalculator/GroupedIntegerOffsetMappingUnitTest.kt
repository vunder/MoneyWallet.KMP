package ru.alexeystarchikov.moneywallet.loan_calculator

import ru.alexeystarchikov.moneywallet.loanCalculator.GroupedIntegerOffsetMapping
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedIntegerOffsetMappingUnitTest {
    private lateinit var sut: GroupedIntegerOffsetMapping

    @Test
    fun `originalToTransformed should process 1_000_000`() {
        sut = GroupedIntegerOffsetMapping("1000000", "1 000 000")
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
    fun `transformedToOriginal should process 1_000_000`() {
        sut = GroupedIntegerOffsetMapping("1000000", "1 000 000")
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
}