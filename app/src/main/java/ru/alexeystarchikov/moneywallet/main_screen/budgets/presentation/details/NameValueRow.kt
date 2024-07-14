package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun NameValueRow(name: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        NameText(name)
        ValueText(value)
    }
}

@Composable
fun NameText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface)
    )
}

@Composable
fun ValueText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)
    )
}

@PreviewLightDark
@Composable
private fun PreviewNameValueRow() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        NameValueRow(name = "Parameter1", value = "Some value")
    }
}

@PreviewLightDark
@Composable
private fun PreviewNameText() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        NameText("Some parameter")
    }
}

@PreviewLightDark
@Composable
private fun PreviewValueText() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ValueText("Some value")
    }
}
