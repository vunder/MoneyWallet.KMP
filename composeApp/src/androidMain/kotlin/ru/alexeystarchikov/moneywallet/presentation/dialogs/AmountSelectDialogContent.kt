package ru.alexeystarchikov.moneywallet.presentation.dialogs

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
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
    val history by viewModel.history.collectAsState()
    val currentNumber by viewModel.currentNumber.collectAsState(initial = "")
    val canHaveDecimals by viewModel.canHaveDecimals.collectAsState(initial = false)

    Surface {
        Column(Modifier.padding(16.dp)) {
            AmountSelectDialogContentInternal(
                historyText = history,
                resultText = currentNumber,
                hasDecimals = canHaveDecimals,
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
                onAmountSelected = {
                    viewModel.equals()
                    onAmountSelected()
                }
            )

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.dialog_cancel)) }

                TextButton(onClick = {
                    viewModel.equals()
                    onAmountSelected()
                }) { Text(stringResource(id = R.string.dialog_ok)) }
            }
        }
    }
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
    val focusRequester = remember { FocusRequester() }

    LazyVerticalGrid(
        modifier = Modifier
            .fillMaxWidth()
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN)
                    return@onKeyEvent false

                val keyCode = event.nativeKeyEvent.keyCode
                when {
                    keyCode == KeyEvent.KEYCODE_8 && event.nativeKeyEvent.isShiftPressed ->
                        onMultiply()

                    keyCode == KeyEvent.KEYCODE_EQUALS && event.nativeKeyEvent.isShiftPressed ->
                        onAdd()

                    else ->
                        when (keyCode) {
                            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                                onDigit((keyCode - KeyEvent.KEYCODE_0).toString())

                            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 ->
                                onDigit((keyCode - KeyEvent.KEYCODE_NUMPAD_9).toString())

                            KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_NUMPAD_EQUALS ->
                                onCalculate()

                            KeyEvent.KEYCODE_PLUS ->
                                onAdd()

                            KeyEvent.KEYCODE_MINUS ->
                                onSubtract()

                            KeyEvent.KEYCODE_NUMPAD_MULTIPLY ->
                                onMultiply()

                            KeyEvent.KEYCODE_SLASH, KeyEvent.KEYCODE_NUMPAD_DIVIDE ->
                                onDivide()

                            KeyEvent.KEYCODE_NUMPAD_DOT, KeyEvent.KEYCODE_NUMPAD_COMMA, KeyEvent.KEYCODE_COMMA ->
                                onSeparator()

                            KeyEvent.KEYCODE_DEL ->
                                onBackspace()

                            KeyEvent.KEYCODE_ESCAPE ->
                                onDismiss()

                            KeyEvent.KEYCODE_ENTER ->
                                onAmountSelected()

                            else -> return@onKeyEvent false
                        }
                }

                return@onKeyEvent true
            }
            .focusRequester(focusRequester)
            .focusable(),
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(span = { GridItemSpan(4) }) {
            Text(
                text = historyText,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        item(span = { GridItemSpan(4) }) {
            Text(
                text = resultText,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.onSurface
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
    }

    LaunchedEffect(Unit) {
        // Focus processing
        // With requestFocus call only first button (reset) is getting focus
        // and after pressing ENTER data is being reset,
        // rather behave as "OK" click
        focusRequester.requestFocus()
        focusRequester.freeFocus()
        focusRequester.captureFocus()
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
        ButtonText(text, color = MaterialTheme.colorScheme.onSecondary)
    }
}

@Composable
private fun BackspaceButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outline)
    ) {
        ButtonText("&lt;", color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
    ) {
        ButtonText("C", color = MaterialTheme.colorScheme.onTertiary)
    }
}

@Composable
private fun EqualsButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        ButtonText("&#61;", color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
private fun ButtonText(text: String, color: Color? = null) =
    Text(
        text = text.parseAsHtml().toString(),
        color = color ?: MaterialTheme.colorScheme.onSurface,
        fontSize = 20.sp
    )

@PreviewLightDark
@Composable
private fun PreviewAmountSelectDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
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
