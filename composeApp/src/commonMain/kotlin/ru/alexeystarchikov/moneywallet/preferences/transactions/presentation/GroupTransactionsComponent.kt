package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.JoinFull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_trn_group_transactions
import moneywallet.composeapp.generated.resources.prefs_trn_group_transactions_description
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun GroupTransactionsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_group_transactions),
        description = stringResource(Res.string.prefs_trn_group_transactions_description),
        state = value,
        icon = Icons.Default.JoinFull,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewGroupTransactionsComponent() {
    AppTheme {
        GroupTransactionsComponent(remember { mutableStateOf(false) }) {}
    }
}
