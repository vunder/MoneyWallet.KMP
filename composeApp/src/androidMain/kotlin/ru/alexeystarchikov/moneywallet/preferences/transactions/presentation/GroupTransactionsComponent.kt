package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.JoinFull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun GroupTransactionsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_group_transactions),
        description = stringResource(id = R.string.prefs_trn_group_transactions_description),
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
