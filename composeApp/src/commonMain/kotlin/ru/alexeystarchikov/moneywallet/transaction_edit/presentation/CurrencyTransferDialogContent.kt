package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.currency_transfer
import moneywallet.composeapp.generated.resources.currency_transfer_dest
import moneywallet.composeapp.generated.resources.currency_transfer_source
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SyncButton
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState
import kotlin.uuid.Uuid

@Composable
fun CurrencyTransferDialogContent(
    modifier: Modifier = Modifier,
    sourceCode: State<String>,
    destCode: State<String>,
    rate: State<String>,
    onRateChange: (String) -> Unit,
    onRateRefresh: () -> Unit,
    refreshRateState: State<RefreshRateState>,
    sourceCurrency: State<CurrencyUiModel>,
    destCurrency: State<CurrencyUiModel>,
    sourceAmount: State<String>,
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
                    modifier = Modifier
                        .weight(.5f)
                        .padding(end = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(stringResource(Res.string.currency_transfer_source))
                    Text(stringResource(Res.string.currency_transfer_dest))
//                    Text(stringResource(Res.string.DateText))
                }
                Column(
                    modifier = Modifier
                        .weight(.5f)
                        .padding(start = 8.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(text = "${sourceCurrency.value.name}, ${sourceCurrency.value.code}")
                    Text(text = "${destCurrency.value.name}, ${destCurrency.value.code}")
//                    Text(LocalDateTime.now().toString())
                }
            }
            Spacer(Modifier.size(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = sourceCode.value)
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = "1",
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        colors = TextFieldDefaults.colors(
                            disabledContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
                Text("=")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = rate.value,
                        onValueChange = onRateChange,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    Text(text = destCode.value)
                }
            }
            SyncButton(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = true,
                isRunning = refreshRateState.value is RefreshRateState.Refreshing,
                onClick = onRateRefresh
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = sourceCurrency.value.code)
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = sourceAmount.value,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        colors = TextFieldDefaults.colors(
                            disabledContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
                Text("=")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        modifier = Modifier.width(100.dp),
                        value = destAmount.value,
                        onValueChange = onDestAmountChange,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    Text(text = destCurrency.value.code)
                }
            }

            Spacer(Modifier.size(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(onClick = onConfirm) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewCurrencyTransferDialogContent() {
    AppTheme {
        CurrencyTransferDialogContent(
            sourceCode = remember { mutableStateOf("EUR") },
            destCode = remember { mutableStateOf("USD") },
            rate = remember { mutableStateOf("1.4102") },
            onRateChange = {},
            onRateRefresh = {},
            refreshRateState = remember { mutableStateOf(RefreshRateState.None) },
            sourceCurrency = remember {
                mutableStateOf(
                    CurrencyUiModel(
                        Uuid.new(),
                        "Euro",
                        "EUR",
                        "e",
                        2
                    )
                )
            },
            destCurrency = remember {
                mutableStateOf(
                    CurrencyUiModel(
                        Uuid.new(),
                        "US Dollar",
                        "USD",
                        "s",
                        2
                    )
                )
            },
            sourceAmount = remember { mutableStateOf("1200") },
            destAmount = remember { mutableStateOf("1692.24") },
            onDestAmountChange = {},
            onConfirm = {},
            onDismiss = {}
        )
    }
}