package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TransactionEditRecurringScreen(
    modifier: Modifier = Modifier,
    type: State<ScheduleType>,
    onTypeChange: (ScheduleType) -> Unit
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        RecurringTypeSelector(
            modifier = Modifier.fillMaxWidth(),
            value = type,
            onValueChange = onTypeChange
        )
        Switch(checked = true, onCheckedChange = {})
    }
}

@PreviewDynamicColors
@PreviewLightDark
@Composable
private fun PreviewTransactionEditRecurringScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme(), useDynamicColor = true) {
        TransactionEditRecurringScreen(
            type = remember { mutableStateOf(ScheduleType.EveryWeek) },
            onTypeChange = {}
        )
    }
}