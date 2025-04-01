package ru.alexeystarchikov.moneywallet.accounts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionHeader(
    modifier: Modifier = Modifier,
    date: String,
    amount: String,
    total: String
) {
    Column(
        modifier = modifier
            .background(color = MaterialTheme.colorScheme.primary)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(
            text = date,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = amount,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = total,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Preview
@Composable
private fun PreviewProjectionHeader() {
    AppTheme {
        ProjectionHeader(
            date = "April 2023",
            amount = "$100 500.12",
            total = "$534 012.87"
        )
    }
}
