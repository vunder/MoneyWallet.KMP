package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 *  1000000 => 1 000 000
 */
object GroupedIntegerTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        var output = ""
        val length = text.length
        for (i in text.text.indices) {
            if (i > 0 && i != (length - 1) && (length - i) % 3 == 0)
                output += " "
            output += text.text[i]
        }
        return TransformedText(
            AnnotatedString(output),
            GroupedIntegerOffsetMapping(text.text, output)
        )
    }
}
