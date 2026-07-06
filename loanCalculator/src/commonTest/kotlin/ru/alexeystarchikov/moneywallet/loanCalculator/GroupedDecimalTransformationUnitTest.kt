package ru.alexeystarchikov.moneywallet.loan_calculator

import androidx.compose.ui.text.AnnotatedString
import ru.alexeystarchikov.moneywallet.loanCalculator.GroupedDecimalTransformation
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedDecimalTransformationUnitTest {
    private val sut = GroupedDecimalTransformation('.')

    @Test
    fun `should transform integer text`() {
        mapOf(
            "" to "",
            "1" to "1",
            "12" to "12",
            "123" to "123",
            "1234" to "1 234",
            "12345" to "12 345",
            "123456" to "123 456",
            "1234567" to "1 234 567",
            "12345678" to "12 345 678",
            "123456789" to "123 456 789",
            "1234567890" to "1 234 567 890",
        ).forEach { (value, expected) ->
            val result = sut.filter(AnnotatedString(value))

            assertEquals(expected, result.text.text)
        }
    }

    @Test
    fun `should transform decimal text`() {
        mapOf(
            "1.234567890" to "1.234567890",
            "12.34567890" to "12.34567890",
            "123.4567890" to "123.4567890",
            "1234.567890" to "1 234.567890",
            "12345.67890" to "12 345.67890",
            "123456.7890" to "123 456.7890",
            "1234567.890" to "1 234 567.890",
            "12345678.90" to "12 345 678.90",
            "123456789.0" to "123 456 789.0",
            "1234567890.0" to "1 234 567 890.0",
            "1." to "1.",
        ).forEach { (value, expected) ->
            val result = sut.filter(AnnotatedString(value))

            assertEquals(expected, result.text.text)
        }
    }
}