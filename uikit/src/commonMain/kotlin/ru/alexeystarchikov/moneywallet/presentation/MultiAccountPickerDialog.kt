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
import androidx.compose.runtime.mutableStateSetOf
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
 * Multi-select counterpart of [AccountPickerDialog]. [onConfirm] gets null when every account is
 * selected, so that accounts created later are included too.
 */
@Composable
fun MultiAccountPickerDialog(
    title: String,
    accounts: ImmutableList<AccountPickerItem>,
    selectedIds: List<Uuid>,
    onDismiss: () -> Unit,
    onConfirm: (List<Uuid>?) -> Unit
) {
    val selected = remember(selectedIds) { mutableStateSetOf(*selectedIds.toTypedArray()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = accounts.isNotEmpty(),
                        onClick = {
                            selected.clear()
                            selected.addAll(accounts.map { it.id })
                        }
                    ) {
                        Text(stringResource(Res.string.account_picker_check_all))
                    }
                    Button(onClick = { selected.clear() }) {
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
                        val isSelected = account.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected)
                                            selected.remove(account.id)
                                        else
                                            selected.add(account.id)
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
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.account_picker_cancel))
            }
        },
        confirmButton = {
            TextButton(
                // Without accounts (still loading) "all selected" can't be told from a partial selection
                enabled = accounts.isNotEmpty() && selected.isNotEmpty(),
                onClick = {
                    onConfirm(if (selected.size == accounts.size) null else selected.toList())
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
    val card = AccountPickerItem(Uuid.random(), "Credit Card", "-$29654.34", true)
    AppTheme {
        MultiAccountPickerDialog("Accounts", persistentListOf(cash, card), listOf(cash.id), {}, {})
    }
}
