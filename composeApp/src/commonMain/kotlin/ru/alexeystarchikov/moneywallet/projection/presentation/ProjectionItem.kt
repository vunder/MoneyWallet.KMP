package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionItem(
    modifier: Modifier = Modifier,
    date: String,
    year: String,
    source: String,
    dest: String,
    receiver: String,
    project: String,
    memo: String,
    amount: String,
    account: String,
    balance: String,
) {
    Row(modifier = modifier) {
        Column(
            modifier = Modifier.padding(end = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.End
        ) {
            if (year.isNotBlank()) {
                Text(
                    text = year,
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 9.sp,
                    lineHeight = 11.sp
                )
            }
            Text(
                text = date,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                lineHeight = 14.sp
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Column(modifier = Modifier.weight(1f)) {
                    if (source.isNotBlank()) {
                        Text(
                            text = source,
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 9.sp,
                            lineHeight = 11.sp
                        )
                    }
                    if (dest.isNotBlank()) {
                        Text(
                            text = dest,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp,
                            lineHeight = 14.sp
                        )
                    }
                    if (receiver.isNotBlank()) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = receiver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (project.isNotBlank()) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = project,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = amount,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                    )
                    Text(
                        text = account,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = balance,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (memo.isNotBlank()) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth(),
//                        .padding(top = 2.dp),
                    text = memo,
                    style = MaterialTheme.typography.bodyMedium,//.copy(color = MaterialTheme.colorScheme.onSurface),
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewProjectionItem() {
    AppTheme {
        ProjectionItem(
            modifier = Modifier.width(500.dp),
            date = "30.08",
            year = "",
            source = "Home:Furniture",
            dest = "",
            receiver = "IKEA",
            project = "New flat",
            memo = "Regular payment in August 2025 with some multi-line text",
            amount = "$221.14",
            account = "Chase Bank",
            balance = "$20 449,15"
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionItemTransfer() {
    AppTheme {
        ProjectionItem(
            modifier = Modifier.width(500.dp),
            date = "30.08",
            year = "",
            source = "[Saving account]",
            dest = "[Chase Bank]",
            receiver = "",
            project = "",
            memo = "Regular payment in August 2025",
            amount = "$550",
            account = "Chase Bank",
            balance = "$20 449,15"
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionItemWithNoMemo() {
    AppTheme {
        ProjectionItem(
            modifier = Modifier.width(500.dp),
            date = "30.08",
            year = "",
            source = "Home:Furniture",
            dest = "",
            receiver = "IKEA",
            project = "New flat",
            memo = "",
            amount = "$221.14",
            account = "Chase Bank",
            balance = "$20 449,15"
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionItemWithYear() {
    AppTheme {
        ProjectionItem(
            modifier = Modifier.width(500.dp),
            date = "30.08",
            year = "2026",
            source = "Home:Furniture",
            dest = "",
            receiver = "IKEA",
            project = "New flat",
            memo = "",
            amount = "$221.14",
            account = "Chase Bank",
            balance = "$20 449,15"
        )
    }
}