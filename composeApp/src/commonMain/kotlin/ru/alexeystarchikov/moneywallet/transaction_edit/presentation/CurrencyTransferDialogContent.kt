package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalGridApi
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.currencies.generated.resources.Res
import moneywallet.currencies.generated.resources.currency_transfer
import moneywallet.currencies.generated.resources.currency_transfer_dest
import moneywallet.currencies.generated.resources.currency_transfer_source
import moneywallet.currencies.generated.resources.dialog_cancel
import moneywallet.currencies.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SyncButton
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CurrencyTransferUiState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState

@OptIn(ExperimentalGridApi::class)
@Composable
fun CurrencyTransferDialogContent(
    modifier: Modifier = Modifier,
    state: State<CurrencyTransferUiState>,
    rate: State<String>,
    onRateChange: (String) -> Unit,
    onRateRefresh: () -> Unit,
    destAmount: State<String>,
    onDestAmountChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface {
        Column(modifier) {
            Text(
                text = stringResource(Res.string.currency_transfer),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.size(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(stringResource(Res.string.currency_transfer_source))
                    Text(stringResource(Res.string.currency_transfer_dest))
//                    Text(stringResource(Res.string.DateText))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(text = state.value.sourceCurrencyTitle)
                    Text(text = state.value.destCurrencyTitle)
//                    Text(LocalDateTime.now().toString())
                }
            }
            Spacer(Modifier.size(16.dp))
            Grid(
                modifier = Modifier.fillMaxWidth(),
                config = {
                    column(GridTrackSize.MinContent)
                    column(GridTrackSize.MinMax(100.dp, 1.fr))
                    column(GridTrackSize.MinContent)
                    column(GridTrackSize.MinMax(100.dp, 1.fr))
                    column(GridTrackSize.MinContent)
                    repeat(3) {
                        row(GridTrackSize.Auto)
                    }
                }
            ) {
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.CenterStart),
                    text = state.value.currencyCode
                )
                TextField(
                    modifier = Modifier,//.width(100.dp),
                    value = "1",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    colors = TextFieldDefaults.colors(
                        disabledContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.Center),
                    text = "="
                )
                TextField(
                    modifier = Modifier,//.width(160.dp),
                    value = rate.value,
                    onValueChange = onRateChange,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    isError = state.value.exchangeRateError,
                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.CenterEnd),
                    text = state.value.exchangeCurrencyCode
                )
                //
                SyncButton(
                    modifier = Modifier.gridItem(columnSpan = 5, alignment = Alignment.Center),
                    enabled = true,
                    isRunning = state.value.refreshRateState is RefreshRateState.Refreshing,
                    onClick = onRateRefresh
                )
                //
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.CenterStart),
                    text = state.value.currencyCode
                )
                TextField(
                    modifier = Modifier,//.width(100.dp),
                    value = state.value.sourceAmountText,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    colors = TextFieldDefaults.colors(
                        disabledContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.Center),
                    text = "="
                )
                TextField(
                    modifier = Modifier,//.width(160.dp),
                    value = destAmount.value,
                    onValueChange = onDestAmountChange,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    isError = state.value.amountError,
                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    modifier = Modifier.gridItem(alignment = Alignment.CenterEnd),
                    text = state.value.exchangeCurrencyCode
                )
            }

            Spacer(Modifier.size(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(
                    onClick = onConfirm,
                    enabled = state.value.let { !it.exchangeRateError && !it.amountError }
                ) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun PreviewCurrencyTransferDialogContent400() {
    AppTheme {
        CurrencyTransferDialogContent(
            state = remember {
                mutableStateOf(
                    CurrencyTransferUiState(
                        sourceCurrencyTitle = "Currency1 [USD]",
                        destCurrencyTitle = "Currency2 [EUR]",
                        currencyCode = "EUR",
                        exchangeCurrencyCode = "USD",
                        sourceAmountText = "1200",
                        exchangeRateText = "",
                        exchangeRateError = false,
                        amountText = "",
                        amountError = false,
                        refreshRateState = RefreshRateState.None
                    )
                )
            },
            rate = remember { mutableStateOf("1.4102") },
            onRateChange = {},
            onRateRefresh = {},
            destAmount = remember { mutableStateOf("1692.24") },
            onDestAmountChange = {},
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Preview(widthDp = 600)
@Composable
private fun PreviewCurrencyTransferDialogContent600() {
    AppTheme {
        CurrencyTransferDialogContent(
            state = remember {
                mutableStateOf(
                    CurrencyTransferUiState(
                        sourceCurrencyTitle = "Currency1 [USD]",
                        destCurrencyTitle = "Currency2 [EUR]",
                        currencyCode = "EUR",
                        exchangeCurrencyCode = "USD",
                        sourceAmountText = "1200",
                        exchangeRateText = "",
                        exchangeRateError = false,
                        amountText = "",
                        amountError = false,
                        refreshRateState = RefreshRateState.None
                    )
                )
            },
            rate = remember { mutableStateOf("1.4102") },
            onRateChange = {},
            onRateRefresh = {},
            destAmount = remember { mutableStateOf("1692.24") },
            onDestAmountChange = {},
            onConfirm = {},
            onDismiss = {}
        )
    }
}
