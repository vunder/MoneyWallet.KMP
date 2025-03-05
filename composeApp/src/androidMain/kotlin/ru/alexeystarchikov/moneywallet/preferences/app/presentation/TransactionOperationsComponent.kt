package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsMultipleSelector
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun TransactionOperationsComponent(
    value: TransactionOperations,
    onChange: (TransactionOperations) -> Unit
) {
    SettingsMultipleSelector(
        name = stringResource(id = R.string.prefs_app_transaction_operation),
        items = persistentMapOf(
            TransactionOperations.Confirm to stringResource(id = R.string.transaction_confirm),
            TransactionOperations.Delete to stringResource(id = R.string.budget_delete),
            TransactionOperations.Duplicate to stringResource(id = R.string.transaction_duplicate),
            TransactionOperations.Schedule to stringResource(id = R.string.transaction_schedule),
            TransactionOperations.ChangeReceiver to stringResource(id = R.string.transactions_change_receiver),
            TransactionOperations.ClearReceiver to stringResource(id = R.string.transactions_clear_receiver),
            TransactionOperations.ChangeCategory to stringResource(id = R.string.transactions_change_category),
            TransactionOperations.ChangeProject to stringResource(id = R.string.transactions_change_project),
            TransactionOperations.ClearProject to stringResource(id = R.string.transactions_clear_project),
            TransactionOperations.ChangeTags to stringResource(id = R.string.transactions_change_tags),
            TransactionOperations.ClearTags to stringResource(id = R.string.transactions_clear_tags),
            TransactionOperations.ClearLocation to stringResource(id = R.string.transaction_remove_location),
        ),
        selected = value.split().toImmutableList(),
        onSave = {
            onChange(
                if (it.isEmpty())
                    TransactionOperations(0)
                else
                    it.reduce { a, b -> a + b })
        }
    )
}

@Preview
@Composable
private fun PreviewTransactionOperationsComponent() {
    AppTheme {
        TransactionOperationsComponent(
            value = TransactionOperations(78),
            onChange = {}
        )
    }
}
