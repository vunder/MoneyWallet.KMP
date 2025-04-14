package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.text.font.FontWeight
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource

@Composable
fun AmountInSplitsComponent(value: State<String>) {
    Column {
        Text(
            text = stringResource(Res.string.AmountText),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = value.value,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}