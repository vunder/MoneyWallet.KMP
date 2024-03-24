package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CurrencyListItem(item: CurrencyModel, onLongClick: (CurrencyModel) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { onLongClick(item) }
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row {
                Text(
                    text = item.isoCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                )
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                    maxLines = 1
                )
            }

            if (item.isMain)
                Text(
                    text = stringResource(id = R.string.currency_maincurrency),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp
                )
        }

        if (!item.isMain)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = item.rateText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 18.sp,
                    maxLines = 1
                )
                Text(
                    text = item.dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
            }
    }
}
