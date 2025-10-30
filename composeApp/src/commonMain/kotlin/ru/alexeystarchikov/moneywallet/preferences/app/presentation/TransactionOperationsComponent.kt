package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.prefs_app_transaction_operation
import moneywallet.composeapp.generated.resources.transaction_confirm
import moneywallet.composeapp.generated.resources.transaction_duplicate
import moneywallet.composeapp.generated.resources.transaction_remove_location
import moneywallet.composeapp.generated.resources.transaction_schedule
import moneywallet.composeapp.generated.resources.transactions_change_category
import moneywallet.composeapp.generated.resources.transactions_change_project
import moneywallet.composeapp.generated.resources.transactions_change_receiver
import moneywallet.composeapp.generated.resources.transactions_change_tags
import moneywallet.composeapp.generated.resources.transactions_clear_project
import moneywallet.composeapp.generated.resources.transactions_clear_receiver
import moneywallet.composeapp.generated.resources.transactions_clear_tags
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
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
        name = stringResource(Res.string.prefs_app_transaction_operation),
        items = persistentMapOf(
            TransactionOperations.Confirm to stringResource(Res.string.transaction_confirm),
            TransactionOperations.Delete to stringResource(Res.string.budget_delete),
            TransactionOperations.Duplicate to stringResource(Res.string.transaction_duplicate),
            TransactionOperations.Schedule to stringResource(Res.string.transaction_schedule),
            TransactionOperations.ChangeReceiver to stringResource(Res.string.transactions_change_receiver),
            TransactionOperations.ClearReceiver to stringResource(Res.string.transactions_clear_receiver),
            TransactionOperations.ChangeCategory to stringResource(Res.string.transactions_change_category),
            TransactionOperations.ChangeProject to stringResource(Res.string.transactions_change_project),
            TransactionOperations.ClearProject to stringResource(Res.string.transactions_clear_project),
            TransactionOperations.ChangeTags to stringResource(Res.string.transactions_change_tags),
            TransactionOperations.ClearTags to stringResource(Res.string.transactions_clear_tags),
            TransactionOperations.ClearLocation to stringResource(Res.string.transaction_remove_location),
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
