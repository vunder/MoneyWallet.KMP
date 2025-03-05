@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CurrencyListItem(item: CurrencyModel, onLongClick: (CurrencyModel) -> Unit) {
    var width by remember { mutableFloatStateOf(0f) }
    var col1Width by remember { mutableFloatStateOf(0f) }
    var col2Width by remember { mutableFloatStateOf(0f) }
    var col3Width by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { onLongClick(item) }
            )
            .padding(16.dp)
            .onSizeChanged {
                with(density) { width = it.width.toDp().value }
            },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row {
                Text(
                    text = item.isoCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                    onTextLayout = { with(density) { col1Width = it.size.width.toDp().value } }
                )
                Text(
                    modifier = Modifier
                        .requiredWidthIn(max = (width - col1Width - maxOf(col2Width, col3Width)).dp)
                        .padding(start = 16.dp, end = 8.dp),
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                    maxLines = 2,
                    softWrap = true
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
                    maxLines = 1,
                    onTextLayout = { with(density) { col2Width = it.size.width.toDp().value } }
                )
                Text(
                    text = item.dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    onTextLayout = { with(density) { col3Width = it.size.width.toDp().value } }
                )
            }
    }
}

@PreviewLightDark
@Composable
private fun PreviewCurrencyListItemWithLongName() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CurrencyListItem(
            item = CurrencyModel(
                id = Uuid.new(),
                name = "Sss qqqq wwww eeee rreer ttt 1122334523",
                isoCode = "USD",
                suffix = "$",
                isMain = false,
                rateText = "1.0235",
                dateText = "6 Oct. 2023"
            ),
            onLongClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewCurrencyListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CurrencyListItem(
            item = CurrencyModel(
                id = Uuid.new(),
                name = "US Dollar",
                isoCode = "USD",
                suffix = "$",
                isMain = false,
                rateText = "1.0235",
                dateText = "6 Oct. 2023"
            ),
            onLongClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewCurrencyListItemMain() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CurrencyListItem(
            item = CurrencyModel(
                id = Uuid.new(),
                name = "Sss qqqq wwww eeee rrr ttt1122334523",
                isoCode = "USD",
                suffix = "$",
                isMain = true,
                rateText = "1.0235",
                dateText = "6 Oct. 2023"
            ),
            onLongClick = {}
        )
    }
}
