package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.transactions_kit.generated.resources.day_text
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.transactions_kit.generated.resources.month_text
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_data_format_date
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_data_format_number
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_data_format_number_empty_separator
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_data_format_result
import moneywallet.transactions_kit.generated.resources.year_text
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
fun ExportDataFormatDialog(
    dateFormat: String,
    decimalSeparator: String,
    groupSeparator: String,
    onConfirm: (format: String, decimal: String, group: String) -> Unit,
    onDismiss: () -> Unit
) {
    var sampleFormat by remember { mutableStateOf(dateFormat) }
    var sampleDecimalSeparator by remember { mutableStateOf(decimalSeparator) }
    var sampleGroupSeparator by remember { mutableStateOf(groupSeparator) }
    var prevSampleValue = ""
    val sampleNumber = remember(sampleDecimalSeparator, sampleGroupSeparator) {
        if (sampleDecimalSeparator.isNotEmpty() && sampleGroupSeparator.isNotEmpty())
            try {
                prevSampleValue = currentPlatform.formatNumber(
                    123456.789,
                    sampleDecimalSeparator.firstOrNull() ?: '.',
                    sampleGroupSeparator.firstOrNull() ?: ' '
                )
            } catch (_: Throwable) {
            }
        prevSampleValue
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.prefs_database_export_csv_data_format_date),
                    style = MaterialTheme.typography.titleMedium
                )

                val items = mutableListOf<Char>()
                val pos = arrayOf(
                    dateFormat.indexOf("d"),
                    dateFormat.indexOf("M"),
                    dateFormat.indexOf("y")
                )
                pos.sort()
                pos.forEach { p ->
                    when (p) {
                        dateFormat.indexOf("d") -> items.add('d')
                        dateFormat.indexOf("M") -> items.add('M')
                        dateFormat.indexOf("y") -> items.add('y')
                    }
                }
                FormatListComponent(
                    items = items,
                    onOrderChange = {
                        sampleFormat = getFormat(it)
                    }
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = stringResource(Res.string.prefs_database_export_csv_data_format_result))
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = LocalDate.Format { byUnicodePattern(sampleFormat) }
                            .format(currentLocalDateTime().date),
                        color = customColors.colorAccent,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.size(16.dp))

                Text(
                    text = stringResource(Res.string.prefs_database_export_csv_data_format_number),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = sampleDecimalSeparator,
                        onValueChange = { sampleDecimalSeparator = it },
                        singleLine = true,
                        isError = sampleDecimalSeparator.isEmpty(),
                        supportingText = {
                            if (sampleDecimalSeparator.isEmpty())
                                Text(stringResource(Res.string.prefs_database_export_csv_data_format_number_empty_separator))
                        }
                    )
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = sampleGroupSeparator,
                        onValueChange = { sampleGroupSeparator = it },
                        singleLine = true,
                        isError = sampleGroupSeparator.isEmpty(),
                        supportingText = {
                            if (sampleGroupSeparator.isEmpty())
                                Text(stringResource(Res.string.prefs_database_export_csv_data_format_number_empty_separator))
                        }
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = stringResource(Res.string.prefs_database_export_csv_data_format_result))
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = sampleNumber,
                        color = customColors.colorAccent,
                        fontSize = 18.sp
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        sampleFormat,
                        sampleDecimalSeparator,
                        sampleGroupSeparator
                    )
                },
                enabled = sampleDecimalSeparator.isNotEmpty() && sampleGroupSeparator.isNotEmpty()
            ) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Composable
fun FormatListComponent(
    modifier: Modifier = Modifier,
    items: List<Char>,
    onOrderChange: (List<Char>) -> Unit
) {
    var data by remember { mutableStateOf(items) }
    val lazyListState = rememberLazyListState()
    val state = rememberReorderableLazyListState(lazyListState) { from, to ->
        data = data.toMutableList().apply {
            add(to.index, removeAt(from.index))
            onOrderChange(this)
        }
    }
    LazyColumn(
        state = lazyListState,
        modifier = modifier
    ) {
        items(count = data.size, key = { data[it] }) { index ->
            ReorderableItem(state = state, key = data[index]) { isDragging ->
                val elevation =
                    animateDpAsState(if (isDragging) 16.dp else 0.dp, label = "reorder")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation.value)
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            when (data[index]) {
                                'd' -> moneywallet.transactions_kit.generated.resources.Res.string.day_text
                                'M' -> moneywallet.transactions_kit.generated.resources.Res.string.month_text
                                'y' -> moneywallet.transactions_kit.generated.resources.Res.string.year_text
                                else -> Res.string.dialog_ok
                            }
                        )
                    )
                    Icon(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .draggableHandle(),
                        painter = painterResource(Res.drawable.baseline_reorder_24),
                        contentDescription = null
                    )
                }
            }
        }
    }
}

private fun getFormat(items: List<Char>): String {
    val localFormat =
        "dd.MM.yyyy"//(SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault()) as SimpleDateFormat).toPattern()
    var format = ""
    items.forEachIndexed { i, x ->
        val count = localFormat.count { c -> c == x }
        format += x.toString().repeat(count)
        if (i < (items.size - 1))
            format += "."
    }
    return format
}

@Preview
@Composable
private fun PreviewExportDataFormatDialog() {
    AppTheme {
        ExportDataFormatDialog(
            dateFormat = "MM.dd.yyyy",
            decimalSeparator = ".",
            groupSeparator = ",",
            onConfirm = { _, _, _ -> },
            onDismiss = {}
        )
    }
}

@Preview
@Composable
private fun PreviewFormatListComponent() {
    AppTheme {
        FormatListComponent(
            items = listOf('d', 'M', 'y'),
            onOrderChange = {}
        )
    }
}
