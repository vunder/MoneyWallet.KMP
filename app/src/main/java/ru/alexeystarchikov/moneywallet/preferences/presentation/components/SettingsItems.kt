package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
fun NameItem(text: String, enabled: Boolean = true) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .5f)
        ),
        textAlign = TextAlign.Start,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun ValueItem(text: String, enabled: Boolean = true) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) .5f else .3f)
        ),
        fontSize = 13.sp,
        textAlign = TextAlign.Start
    )
}
