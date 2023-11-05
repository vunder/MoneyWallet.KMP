package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

@Composable
fun CurrencyListScreen(
    modifier: Modifier = Modifier,
    currencies: List<CurrencyWithRate>
) {
    LazyColumn(modifier = modifier) {
        items(items = currencies, key = { it.currency.id }) {
            CurrencyItem(it)
        }
    }
}

@Composable
private fun CurrencyItem(item: CurrencyWithRate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row {
                Text(
                    text = item.currency.isoCode,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                    text = item.currency.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
            }

            if (item.currency.isMain)
                Text(
                    text = stringResource(id = R.string.currency_maincurrency),
                    style = MaterialTheme.typography.bodySmall
                )
        }

        Column(horizontalAlignment = Alignment.End) {
            val rateText = item.rate?.let {
                val format = "%.${max(item.currency.digits, 1) * 2}f"
                String.format(
                    Locale.getDefault(),
                    format,
                    item.rate?.rate
                )
            } ?: "-"
            Text(
                text = rateText,
                fontSize = 18.sp,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            val dateText =
                item.rate?.date?.let { SimpleDateFormat.getDateInstance().format(it) } ?: "-"
            Text(
                text = dateText,
                maxLines = 1
//                fontSize = 18.sp,
//                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}