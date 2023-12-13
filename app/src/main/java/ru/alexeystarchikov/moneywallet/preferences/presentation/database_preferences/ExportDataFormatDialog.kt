package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
                val symbols = DecimalFormatSymbols(Locale.getDefault())
                symbols.decimalSeparator = sampleDecimalSeparator.firstOrNull() ?: Char(0)
                symbols.groupingSeparator = sampleGroupSeparator.firstOrNull() ?: Char(0)
                val format = DecimalFormat(DecimalFormat().toPattern(), symbols)
                prevSampleValue = format.format(123456.789)
            } catch (_: Throwable) {
            }
        prevSampleValue
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(id = R.string.prefs_database_export_csv_data_format_date),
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
                    Text(text = stringResource(id = R.string.prefs_database_export_csv_data_format_result))
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = SimpleDateFormat(sampleFormat, Locale.getDefault()).format(Date()),
                        color = customColors.colorAccent,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.size(16.dp))

                Text(
                    text = stringResource(id = R.string.prefs_database_export_csv_data_format_number),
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
                        maxLines = 1,
                        isError = sampleDecimalSeparator.isEmpty(),
                        supportingText = {
                            if (sampleDecimalSeparator.isEmpty())
                                Text(stringResource(R.string.prefs_database_export_csv_data_format_number_empty_separator))
                        }
                    )
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = sampleGroupSeparator,
                        onValueChange = { sampleGroupSeparator = it },
                        maxLines = 1,
                        isError = sampleGroupSeparator.isEmpty(),
                        supportingText = {
                            if (sampleGroupSeparator.isEmpty())
                                Text(stringResource(R.string.prefs_database_export_csv_data_format_number_empty_separator))
                        }
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = stringResource(id = R.string.prefs_database_export_csv_data_format_result))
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
                Text(text = stringResource(id = R.string.dialog_cancel))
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
                Text(text = stringResource(id = R.string.dialog_ok))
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
    val state = rememberReorderableLazyListState({ from, to ->
        data = data.toMutableList().apply {
            add(to.index, removeAt(from.index))
            onOrderChange(this)
        }
    })
    LazyColumn(
        state = state.listState,
        modifier = modifier
            .reorderable(state)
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
                            id = when (data[index]) {
                                'd' -> R.string.day_text
                                'M' -> R.string.month_text
                                'y' -> R.string.year_text
                                else -> 0
                            }
                        )
                    )
                    Icon(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .detectReorder(state),
                        imageVector = Icons.Default.Menu,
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
