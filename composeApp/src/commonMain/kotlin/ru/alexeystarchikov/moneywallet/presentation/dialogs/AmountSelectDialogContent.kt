package ru.alexeystarchikov.moneywallet.presentation.dialogs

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
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.getStartTextOverflow
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

@Composable
fun AmountSelectDialogContent(
    viewModel: AmountViewModel,
    onDismiss: () -> Unit,
    onAmountSelected: () -> Unit
) {
    val history = viewModel.history.collectAsState()
    val currentNumber = viewModel.currentNumber.collectAsState(initial = "")
    val canHaveDecimals = viewModel.canHaveDecimals.collectAsState(initial = false)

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
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dialog_cancel)) }

                TextButton(onClick = {
                    viewModel.equals()
                    onAmountSelected()
                }) { Text(stringResource(Res.string.dialog_ok)) }
            }
        }
    }
}

@Composable
private fun AmountSelectDialogContentInternal(
    historyText: State<String>,
    resultText: State<String>,
    hasDecimals: State<Boolean>,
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
                if (event.type == KeyEventType.KeyDown || event.key == Key.Unknown)
                    return@onKeyEvent false

                Log.d(
                    "",
                    "onKeyEvent with key=${event.key}[${event.key.keyCode}] type=${event.type} utf16CodePoint=${event.utf16CodePoint} - $event"
                )
                val keyCode = event.key
                when {
                    keyCode == Key.Eight && event.isShiftPressed ->
                        onMultiply()

                    keyCode == Key.Equals && event.isShiftPressed ->
                        onAdd()

                    else ->
                        when (keyCode) {
                            Key.NumPad0, Key.Zero -> onDigit("0")
                            Key.NumPad1, Key.One -> onDigit("1")
                            Key.NumPad2, Key.Two -> onDigit("2")
                            Key.NumPad3, Key.Three -> onDigit("3")
                            Key.NumPad4, Key.Four -> onDigit("4")
                            Key.NumPad5, Key.Five -> onDigit("5")
                            Key.NumPad6, Key.Six -> onDigit("6")
                            Key.NumPad7, Key.Seven -> onDigit("7")
                            Key.NumPad8, Key.Eight -> onDigit("8")
                            Key.NumPad9, Key.Nine -> onDigit("9")
//                            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
//                                onDigit((keyCode - KeyEvent.KEYCODE_0).toString())
//
//                            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 ->
//                                onDigit((keyCode - KeyEvent.KEYCODE_NUMPAD_9).toString())

                            Key.Equals, Key.NumPadEquals ->
                                onCalculate()

                            Key.Plus ->
                                onAdd()

                            Key.Minus ->
                                onSubtract()

                            Key.Multiply, Key.NumPadMultiply ->
                                onMultiply()

                            Key.Slash, Key.NumPadDivide ->
                                onDivide()

                            Key.NumPadDot, Key.NumPadComma, Key.Comma, Key.Period ->
                                onSeparator()

                            Key.Backspace ->
                                onBackspace()

                            Key.Escape ->
                                onDismiss()

                            Key.Enter, Key.NumPadEnter ->
                                onAmountSelected()

                            else -> {
                                if (keyCode.keyCode == 44L || keyCode.keyCode == 46L) {
                                    // Custom handler for '.' dot (46) and ',' comma (44) since on desktop it might be not handled by Key.NumPadDot, Key.NumPadComma, Key.Comma
                                    onSeparator()
                                    return@onKeyEvent true
                                }
                                return@onKeyEvent false
                            }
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
                text = historyText.value,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                overflow = getStartTextOverflow()
            )
        }
        item(span = { GridItemSpan(4) }) {
            Text(
                text = resultText.value,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item { ClearButton { onClear() } }
        item { BackspaceButton { onBackspace() } }
        item { OperationButton("\u00B1") { onSignChange() } }
        item { OperationButton("\u00F7") { onDivide() } }

        item { DigitsButton("7") { onDigit("7") } }
        item { DigitsButton("8") { onDigit("8") } }
        item { DigitsButton("9") { onDigit("9") } }
        item { OperationButton("\u00D7") { onMultiply() } }

        item { DigitsButton("4") { onDigit("4") } }
        item { DigitsButton("5") { onDigit("5") } }
        item { DigitsButton("6") { onDigit("6") } }
        item { OperationButton("\u002D") { onSubtract() } }

        item { DigitsButton("1") { onDigit("1") } }
        item { DigitsButton("2") { onDigit("2") } }
        item { DigitsButton("3") { onDigit("3") } }
        item { OperationButton("\u002B") { onAdd() } }

        item(span = { GridItemSpan(2) }) {
            DigitsButton("0") { onDigit("0") }
        }
        item { DigitsButton(".", enabled = hasDecimals.value) { onSeparator() } }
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
        ButtonText("\u003C", color = MaterialTheme.colorScheme.outlineVariant)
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
        ButtonText("\u003D", color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
private fun ButtonText(text: String, color: Color? = null) =
    Text(
        text = text,
        color = color ?: MaterialTheme.colorScheme.onSurface,
        fontSize = 20.sp
    )

@Preview
@Composable
private fun PreviewAmountSelectDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AmountSelectDialogContentInternal(
            historyText = remember { mutableStateOf("1+2-10*5") },
            resultText = remember { mutableStateOf("456.78") },
            hasDecimals = remember { mutableStateOf(false) },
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
