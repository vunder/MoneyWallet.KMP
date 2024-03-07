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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.text.parseAsHtml
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
fun AmountSelectDialogContent(onAmountSelected: (BigDecimal?) -> Unit) {
    LazyVerticalGrid(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item { ClearButton("C") }
        item { DeleteButton("&lt;") }
        item { OperationButton("&#177;") }
        item { OperationButton("&#247;") }

        item { DigitsButton("7") }
        item { DigitsButton("8") }
        item { DigitsButton("9") }
        item { OperationButton("&#215;") }

        item { DigitsButton("4") }
        item { DigitsButton("5") }
        item { DigitsButton("6") }
        item { OperationButton("&#45;") }

        item { DigitsButton("1") }
        item { DigitsButton("2") }
        item { DigitsButton("3") }
        item { OperationButton("&#43;") }

        item(span = { GridItemSpan(2) }) { DigitsButton("0") }
        item { DigitsButton(".") }
        item { EqualsButton("&#61;") }

        item(span = { GridItemSpan(4) }) {
            Spacer(modifier = Modifier.size(16.dp))
        }
        item(span = { GridItemSpan(2) }) {
        }
        item {
            TextButton(onClick = {}) { Text(stringResource(id = R.string.dialog_cancel)) }
        }
        item {
            TextButton(onClick = {}) { Text(stringResource(id = R.string.dialog_ok)) }
        }
    }
}

@Composable
private fun DigitsButton(text: String, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = { /*TODO*/ },
        modifier = modifier,
    ) {
        ButtonText(text)
    }
}

@Composable
private fun OperationButton(text: String, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = { /*TODO*/ },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
    ) {
        ButtonText(text)
    }
}

@Composable
private fun DeleteButton(text: String, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = { /*TODO*/ },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outline)
    ) {
        ButtonText(text)
    }
}

@Composable
private fun ClearButton(text: String, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = { /*TODO*/ },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
    ) {
        ButtonText(text)
    }
}

@Composable
private fun EqualsButton(text: String, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = { /*TODO*/ },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        ButtonText(text)
    }
}

@Composable
private fun ButtonText(text: String) = Text(text.parseAsHtml().toString())

@PreviewLightDark
@Composable
private fun PreviewAmountSelectDialogContent() {
    AppTheme {
        AmountSelectDialogContent() {}
    }
}
