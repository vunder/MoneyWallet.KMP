package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.account_picker_cancel
import moneywallet.uikit.generated.resources.account_picker_check_all
import moneywallet.uikit.generated.resources.account_picker_ok
import moneywallet.uikit.generated.resources.account_picker_uncheck_all
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

/**
 * Multi-select counterpart of [AccountPicker]: searchable list with check all / uncheck all. The
 * caller owns the selection and the action that saves it.
 */
@Composable
fun MultiAccountPicker(
    accounts: ImmutableList<AccountPickerItem>,
    selectedIds: Set<Uuid>,
    onSelectionChange: (Set<Uuid>) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = accounts.isNotEmpty(),
                onClick = { onSelectionChange(accounts.map { it.id }.toSet()) }
            ) {
                Text(stringResource(Res.string.account_picker_check_all))
            }
            Button(onClick = { onSelectionChange(emptySet()) }) {
                Text(stringResource(Res.string.account_picker_uncheck_all))
            }
        }

        AccountSearchField(
            modifier = Modifier.padding(vertical = 8.dp),
            query = searchQuery,
            onQueryChange = { searchQuery = it }
        )

        val filteredAccounts = remember(searchQuery, accounts) {
            accounts.filterByName(searchQuery)
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(items = filteredAccounts, key = { it.id }) { account ->
                val isSelected = account.id in selectedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            onClick = {
                                onSelectionChange(
                                    if (isSelected) selectedIds - account.id
                                    else selectedIds + account.id
                                )
                            },
                            role = Role.Checkbox
                        )
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isSelected, onCheckedChange = null)
                    AccountNameAndBalance(account)
                }
            }
        }
    }
}

/**
 * [MultiAccountPicker] in its own dialog. [onConfirm] gets null when every account is selected, so
 * that accounts created later are included too.
 */
@Composable
fun MultiAccountPickerDialog(
    title: String,
    accounts: ImmutableList<AccountPickerItem>,
    selectedIds: List<Uuid>,
    onDismiss: () -> Unit,
    onConfirm: (List<Uuid>?) -> Unit
) {
    var selected by remember(selectedIds) { mutableStateOf(selectedIds.toSet()) }
    // Saved selection may have accounts deleted since. Empty while accounts are still loading.
    val existingSelected = remember(selected, accounts) {
        val accountIds = accounts.map { it.id }.toSet()
        selected.filter { it in accountIds }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            MultiAccountPicker(
                accounts = accounts,
                selectedIds = selected,
                onSelectionChange = { selected = it }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.account_picker_cancel))
            }
        },
        confirmButton = {
            TextButton(
                enabled = existingSelected.isNotEmpty(),
                onClick = {
                    onConfirm(existingSelected.takeIf { it.size < accounts.size })
                }
            ) {
                Text(stringResource(Res.string.account_picker_ok))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewMultiAccountPickerDialog() {
    val cash = AccountPickerItem(Uuid.random(), "Cash", "0p.", false)
    val card = AccountPickerItem(Uuid.random(), "Credit Card", "-$29654.34", true, isClosed = true)
    AppTheme {
        MultiAccountPickerDialog("Accounts", persistentListOf(cash, card), listOf(cash.id), {}, {})
    }
}
