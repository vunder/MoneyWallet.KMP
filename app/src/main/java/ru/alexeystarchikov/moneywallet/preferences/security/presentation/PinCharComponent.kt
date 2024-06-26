package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme


@Composable
fun PinCharComponent(
    index: Int,
    text: String
) {
    val isFocused = text.length == index
    val char = when {
        index >= text.length -> ""
        else -> "\u2B24"
    }
    Text(
        modifier = Modifier
            .size(60.dp)
            .background(
                color = if (isFocused) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                when {
                    isFocused -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                RoundedCornerShape(8.dp)
            )
            .padding(4.dp),
        text = char,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 35.sp
        ),
        color = if (isFocused) {
            MaterialTheme.colorScheme.outlineVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center
    )
}

@PreviewLightDark
@Composable
private fun PreviewEmpty() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PinCharComponent(index = 0, text = "")
    }
}

@PreviewLightDark
@Composable
private fun PreviewNotEmpty() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PinCharComponent(index = 0, text = "00")
    }
}
