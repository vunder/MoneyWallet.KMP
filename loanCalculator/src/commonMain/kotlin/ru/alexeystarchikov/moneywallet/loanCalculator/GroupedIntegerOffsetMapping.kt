package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.compose.ui.text.input.OffsetMapping
import kotlin.math.floor

/**
 *  1000000       1 000 000
 * ^^^^^^^^   => ^^ ^^^ ^^^
 * 01234567   => 01 345 789
 *                 2   6
 */
class GroupedIntegerOffsetMapping(
    originalText: String,
    transformedText: String
) : OffsetMapping {
    private val originalLength = originalText.length
    private val transformedLength = transformedText.length
    private val groupsCount = transformedText.count { it == ' ' }

    override fun originalToTransformed(offset: Int): Int {
        if (groupsCount == 0 || offset == 0)
            return offset
        val groupsAhead = floor((originalLength - offset) / 3.0).toInt()
        return offset + (groupsCount - groupsAhead)
    }

    override fun transformedToOriginal(offset: Int): Int {
        if (groupsCount == 0 || offset == 0)
            return offset
        val groupsAhead = floor((transformedLength - offset) / 4.0).toInt().coerceAtLeast(0)
        return offset - (groupsCount - groupsAhead)
    }
}