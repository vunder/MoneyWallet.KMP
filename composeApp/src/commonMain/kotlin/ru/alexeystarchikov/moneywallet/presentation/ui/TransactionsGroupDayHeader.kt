package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TransactionsGroupDayHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface),
        text = "== $text  ==",
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 18.sp
    )
}

@Preview
@Composable
private fun PreviewTransactionsGroupDayHeader() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        TransactionsGroupDayHeader("2024-03-02")
    }
}
