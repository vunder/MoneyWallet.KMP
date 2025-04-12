package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_settings_accounts
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import kotlin.uuid.Uuid

@Composable
fun AccountSelectDialog(
    allAccounts: List<Account>,
    selectedIds: List<Uuid>?,
    currentSettings: ReportSettings,
    onDismiss: () -> Unit,
    onConfirm: (List<Uuid>?) -> Unit
) {
    val ids = remember(allAccounts, selectedIds, currentSettings) {
        when {
            selectedIds != null -> selectedIds
            currentSettings == ReportSettings.SeveralAccounts ->
                allAccounts.filter { it.isOpen }.take(3).map { it.id }

            else -> allAccounts.map { it.id }
        }
    }

    MultipleSelectionDialog(
        title = stringResource(Res.string.report_settings_accounts),
        allItems = allAccounts.map { Pair(it.id, it.name) },
        selectedIds = ids,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}
