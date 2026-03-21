package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 *  1000000 => 1 000 000
 *  1000000.0 => 1 000 000.0
 *  1000000.1234 => 1 000 000.1234
 */
class GroupedDecimalTransformation(
    private val decimalSeparator: Char
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        var output = ""
        val length = text.text.indexOf(decimalSeparator).takeIf { it > 0 } ?: text.length
        for (i in 0..<length) {
            if (i > 0 && i != (length - 1) && (length - i) % 3 == 0)
                output += " "
            output += text.text[i]
        }
        if (length < text.length) {
            output += decimalSeparator + text.text.substringAfter(decimalSeparator, "")
        }

        return TransformedText(
            AnnotatedString(output),
            GroupedDecimalOffsetMapping(
                text.text,
                output,
                decimalSeparator
            )
        )
    }
}