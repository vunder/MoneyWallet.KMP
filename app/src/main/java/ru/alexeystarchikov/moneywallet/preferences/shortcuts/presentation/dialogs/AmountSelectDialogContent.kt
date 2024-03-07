package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.parseAsHtml
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

@Composable
fun AmountSelectDialogContent(
    viewModel: AmountViewModel,
    onDismiss: () -> Unit,
    onAmountSelected: () -> Unit
) {
    val history by viewModel.history().collectAsState()
    val currentNumber by viewModel.currentNumberText().collectAsState()
    AmountSelectDialogContentInternal(
        historyText = history,
        resultText = currentNumber,
        hasDecimals = viewModel.canHaveDecimalsFlow,
        onDigit = { viewModel.inputNumber(it) },
        onSeparator = { viewModel.separator() },
        onSignChange = { viewModel.sign() },
        onClear = { viewModel.reset() },
        onBackspace = { viewModel.back() },
        onDivide = { viewModel.divide() },
        onMultiply = { viewModel.multiply() },
        onSubtract = { viewModel.minus() },
        onAdd = { viewModel.plus() },
        onCalculate = { viewModel.equals() },
        onDismiss = onDismiss,
        onAmountSelected = onAmountSelected
    )
}

@Composable
private fun AmountSelectDialogContentInternal(
    historyText: String,
    resultText: String,
    hasDecimals: Boolean,
    onDigit: (String) -> Unit,
    onSeparator: () -> Unit,
    onSignChange: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onDivide: () -> Unit,
    onMultiply: () -> Unit,
    onSubtract: () -> Unit,
    onAdd: () -> Unit,
    onCalculate: () -> Unit,
    onDismiss: () -> Unit,
    onAmountSelected: () -> Unit
) {
    LazyVerticalGrid(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(span = { GridItemSpan(4) }) {
            Text(
                text = historyText,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }
        item(span = { GridItemSpan(4) }) {
            Text(
                text = resultText,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                fontSize = 25.sp
            )
        }

        item { ClearButton { onClear() } }
        item { BackspaceButton { onBackspace() } }
        item { OperationButton("&#177;") { onSignChange() } }
        item { OperationButton("&#247;") { onDivide() } }

        item { DigitsButton("7") { onDigit("7") } }
        item { DigitsButton("8") { onDigit("8") } }
        item { DigitsButton("9") { onDigit("9") } }
        item { OperationButton("&#215;") { onMultiply() } }

        item { DigitsButton("4") { onDigit("4") } }
        item { DigitsButton("5") { onDigit("5") } }
        item { DigitsButton("6") { onDigit("6") } }
        item { OperationButton("&#45;") { onSubtract() } }

        item { DigitsButton("1") { onDigit("1") } }
        item { DigitsButton("2") { onDigit("2") } }
        item { DigitsButton("3") { onDigit("3") } }
        item { OperationButton("&#43;") { onAdd() } }

        item(span = { GridItemSpan(2) }) {
            DigitsButton("0") { onDigit("0") }
        }
        item { DigitsButton(".", enabled = hasDecimals) { onSeparator() } }
        item { EqualsButton { onCalculate() } }

        item(span = { GridItemSpan(4) }) {
            Spacer(modifier = Modifier.size(16.dp))
        }
        item(span = { GridItemSpan(2) }) {
        }
        item {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.dialog_cancel)) }
        }
        item {
            TextButton(onClick = onAmountSelected) { Text(stringResource(id = R.string.dialog_ok)) }
        }
    }
}

@Composable
private fun DigitsButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled) {
        ButtonText(text)
    }
}

@Composable
private fun OperationButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
    ) {
        ButtonText(text)
    }
}

@Composable
private fun BackspaceButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outline)
    ) {
        ButtonText("&lt;")
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
    ) {
        ButtonText("C")
    }
}

@Composable
private fun EqualsButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        ButtonText("&#61;")
    }
}

@Composable
private fun ButtonText(text: String) = Text(text.parseAsHtml().toString())

@PreviewLightDark
@Composable
private fun PreviewAmountSelectDialogContent() {
    AppTheme {
        AmountSelectDialogContentInternal(
            historyText = "1+2-10*5",
            resultText = "456.78",
            hasDecimals = false,
            onDigit = {},
            onSeparator = {},
            onSignChange = {},
            onClear = {},
            onBackspace = {},
            onDivide = {},
            onMultiply = {},
            onSubtract = {},
            onAdd = {},
            onCalculate = {},
            onDismiss = {},
            onAmountSelected = {}
        )
    }
}
