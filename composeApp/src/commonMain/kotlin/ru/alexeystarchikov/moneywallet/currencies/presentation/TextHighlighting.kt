package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun String.highlight(template: String): AnnotatedString {
    val spans = mutableListOf<AnnotatedString.Range<SpanStyle>>()
    var start = 0
    var pos: Int
    do {
        pos = this.indexOf(template, start, true)
        if (pos >= 0) {
            spans.add(
                AnnotatedString.Range(
                    SpanStyle(
                        color = customColors.colorAccent,
                        fontWeight = FontWeight.Bold
                    ), pos, pos + template.length
                )
            )
            start = pos + 1
        }
    } while (pos >= 0 && start < this.length)
    return AnnotatedString(this, spans)
}
