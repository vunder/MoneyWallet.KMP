package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsMultipleSelector
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun TransactionTemplateFieldsComponent(
    value: TransactionTemplateFields,
    onChange: (TransactionTemplateFields) -> Unit
) {
    SettingsMultipleSelector(
        name = stringResource(id = R.string.prefs_trn_transaction_template_fields),
        items = persistentMapOf(
            TransactionTemplateFields.Receiver to stringResource(id = R.string.ReceiverText),
            TransactionTemplateFields.Project to stringResource(id = R.string.ProjectText),
            TransactionTemplateFields.Memo to stringResource(id = R.string.MemoText),
            TransactionTemplateFields.Tags to stringResource(id = R.string.transaction_editor_field_tags),
        ),
        selected = value.split().toImmutableList(),
        icon = { Icon(Icons.Default.Checklist, null) },
        onSave = {
            onChange(
                if (it.isEmpty())
                    TransactionTemplateFields(0)
                else
                    it.reduce { a, b -> a + b }
            )
        }
    )
}

@Preview
@Composable
private fun PreviewTransactionTemplateFieldsComponent() {
    AppTheme {
        TransactionTemplateFieldsComponent(
            value = TransactionTemplateFields(111),
            onChange = {}
        )
    }
}
