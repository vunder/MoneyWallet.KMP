package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NameItem(text: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Text(
        modifier = modifier,
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .5f)
        ),
        textAlign = TextAlign.Start,
//        overflow = TextOverflow.Ellipsis,
//        maxLines = 1
    )
}

@Composable
fun ValueItem(text: String, enabled: Boolean = true) {
    Text(
        modifier = Modifier.padding(end = 8.dp),
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) .5f else .3f)
        ),
        fontSize = 14.sp,
        textAlign = TextAlign.Start
    )
}

@Composable
fun PrefsDivider() {
//    Spacer(modifier = Modifier.size(8.dp))
    HorizontalDivider(modifier = Modifier.fillMaxWidth())
}

@Composable
fun EmptyIcon() {
    Spacer(modifier = Modifier.size(24.dp))
}
