package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
fun AmountSelectDialogContent(onAmountSelected: (BigDecimal?) -> Unit) {
}

@Preview
@Composable
private fun PreviewAmountSelectDialogContent() {
    AppTheme {
        AmountSelectDialogContent(){}
    }
}
