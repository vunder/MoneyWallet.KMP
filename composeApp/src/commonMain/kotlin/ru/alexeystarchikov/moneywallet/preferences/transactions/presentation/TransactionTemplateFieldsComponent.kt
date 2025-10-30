package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_trn_transaction_template_fields
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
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
        name = stringResource(Res.string.prefs_trn_transaction_template_fields),
        items = persistentMapOf(
            TransactionTemplateFields.Receiver to stringResource(Res.string.ReceiverText),
            TransactionTemplateFields.Project to stringResource(Res.string.ProjectText),
            TransactionTemplateFields.Memo to stringResource(Res.string.MemoText),
            TransactionTemplateFields.Tags to stringResource(Res.string.transaction_editor_field_tags),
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
