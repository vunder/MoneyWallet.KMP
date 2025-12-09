package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionGroupItem(
    modifier: Modifier = Modifier,
    title: String,
    amount: String,
    balance: String,
) {
    Column(
        modifier = modifier
            .background(color = MaterialTheme.colorScheme.primary)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(
            text = title,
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
                text = balance,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Preview
@Composable
private fun PreviewProjectionGroupItem() {
    AppTheme {
        ProjectionGroupItem(
            title = "April 2023",
            amount = "$100 500.12",
            balance = "$534 012.87"
        )
    }
}
