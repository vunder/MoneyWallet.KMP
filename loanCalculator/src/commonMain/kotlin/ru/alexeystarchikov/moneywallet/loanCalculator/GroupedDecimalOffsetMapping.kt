package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.compose.ui.text.input.OffsetMapping
import kotlin.math.floor

/**
 *  1000000,1       1 000 000,1
 * ^^^^^^^^^^   => ^^ ^^^ ^^^^^
 * 0123456789   => 01 345 78901
 *                 2   6
 */
class GroupedDecimalOffsetMapping(
    originalText: String,
    transformedText: String,
    decimalSeparator: Char
) : OffsetMapping {
    private val originalIntegerLength = originalText
        .indexOf(decimalSeparator)
        .takeIf { it > 0 } ?: originalText.length
    private val originalDecimalLength = originalText.length - originalIntegerLength
    private val transformedIntegerLength = transformedText
        .indexOf(decimalSeparator)
        .takeIf { it > 0 } ?: transformedText.length
    private val transformedDecimalLength = transformedText.length - transformedIntegerLength
    private val groupsCount = transformedText.count { it == ' ' }

    override fun originalToTransformed(offset: Int): Int {
        if (groupsCount == 0 || offset == 0)
            return offset

        if (offset >= originalIntegerLength)
            return offset + groupsCount

        val groupsAhead = floor((originalIntegerLength - offset) / 3.0).toInt()
        return offset + (groupsCount - groupsAhead)
    }

    override fun transformedToOriginal(offset: Int): Int {
        if (groupsCount == 0 || offset == 0)
            return offset

        if (offset >= transformedIntegerLength)
            return offset - groupsCount

        val groupsAhead = floor((transformedIntegerLength - offset) / 4.0).toInt().coerceAtLeast(0)
        return offset - (groupsCount - groupsAhead)
    }
}