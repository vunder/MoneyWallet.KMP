package ru.alexeystarchikov.moneywallet.loan_calculator

import androidx.compose.ui.text.AnnotatedString
import ru.alexeystarchikov.moneywallet.loanCalculator.GroupedIntegerTransformation
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedIntegerTransformationUnitTest {
    private val sut = GroupedIntegerTransformation

    @Test
    fun `should transform text`() {
        mapOf(
            "" to "",
            "1" to "1",
            "12" to "12",
            "123" to "123",
            "1234" to "1 234",
            "12345" to "12 345",
            "123456" to "123 456",
            "1234567" to "1 234 567",
            "1000000" to "1 000 000",
            "12345678" to "12 345 678",
            "123456789" to "123 456 789",
            "1234567890" to "1 234 567 890",
        ).forEach { (value, expected) ->
            val result = sut.filter(AnnotatedString(value))

            assertEquals(expected, result.text.text)
        }
    }
}