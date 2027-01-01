package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_delete_button_yes
import moneywallet.composeapp.generated.resources.account_group_delete_message
import moneywallet.composeapp.generated.resources.account_group_delete_title
import moneywallet.composeapp.generated.resources.account_list_reorder
import moneywallet.composeapp.generated.resources.account_list_show_all
import moneywallet.composeapp.generated.resources.account_list_show_only_open
import moneywallet.composeapp.generated.resources.dialog_cancel
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun AccountsAndGroupsScreen(
    viewModel: AccountListViewModel,
    groupsViewModel: AccountGroupListViewModel,
    openAccountId: Uuid?,
    additionalActions: SnapshotStateMap<Int, @Composable (ColumnScope.() -> Unit)>,
    onCloseMenu: () -> Unit,
    onAccountClick: (Uuid) -> Unit,
    onAccountEdit: (Uuid) -> Unit,
    onAccountProjection: (Uuid) -> Unit,
    onAccountGroupEdit: (Uuid) -> Unit
) {
    val tab by viewModel.tab.collectAsState()
    // Kept here, so that switching between the list and groups does not reset them
    var isClosedExpanded by rememberSaveable { mutableStateOf(false) }
    var collapsedGroups by rememberSaveable { mutableStateOf(listOf<String>()) }
    var reorder by remember { mutableStateOf(false) }
    val viewAccounts by viewModel.showAccounts.collectAsState()

    additionalActions[1] = {
        val showClosedAccounts by viewModel.showClosedAccounts.collectAsState()
        DropdownMenuItem(
            text = {
                ContextMenuText(
                    stringResource(
                        if (showClosedAccounts) Res.string.account_list_show_only_open
                        else Res.string.account_list_show_all
                    )
                )
            },
            onClick = {
                onCloseMenu()
                viewModel.setShowClosedAccounts(!showClosedAccounts)
            }
        )
        DropdownMenuItem(
            enabled = viewAccounts,
            text = { ContextMenuText(stringResource(Res.string.account_list_reorder)) },
            onClick = {
                onCloseMenu()
                reorder = true
            }
        )
    }

    if (reorder) {
        val reorderItems = remember {
            tab.accounts
                .filter { it.account.isOpen }
                .map { it.account.id to it.account.name }
                .toImmutableList()
        }
        ReorderItemsDialog(
            items = reorderItems,
            onDismiss = { reorder = false },
            onConfirm = {
                reorder = false
                viewModel.setOpenAccountsOrder(it)
            }
        )
    }

    val selectedAccount = remember { mutableStateOf<AccountUiModel?>(null) }
    val account2Delete = remember { mutableStateOf<Pair<Uuid, String>?>(null) }
    val accountDetails = remember { mutableStateOf<AccountUiModel?>(null) }
    val accountActions = AccountActions(
        onProjection = { onAccountProjection(it.id) },
        onDetails = { accountDetails.value = it },
        onEdit = { onAccountEdit(it.id) },
        onDelete = { account2Delete.value = it.id to it.name }
    )
    // Runs an action from the sheet and closes it
    fun onSelectedAccount(action: (AccountUiModel) -> Unit) {
        selectedAccount.value?.let(action)
        selectedAccount.value = null
    }
    AccountMenuBottomSheet(
        item = selectedAccount,
        onDismiss = { selectedAccount.value = null },
        onProjectionClick = { onSelectedAccount(accountActions.onProjection) },
        onEditClick = { onSelectedAccount(accountActions.onEdit) },
        onDeleteClick = { onSelectedAccount(accountActions.onDelete) },
        onDetailsClick = { onSelectedAccount(accountActions.onDetails) }
    )
    DeleteAccountDialog(
        item = account2Delete,
        onDismiss = { account2Delete.value = null },
        onConfirm = {
            viewModel.deleteAccount(it)
            account2Delete.value = null
        }
    )
    AccountDetailsBottomSheet(
        item = accountDetails,
        onDismiss = { accountDetails.value = null }
    )

    val header = @Composable {
        AccountsHeader(
            summary = tab.summary,
            isGroups = !viewAccounts,
            onGroupsChange = { viewModel.setViewGroups(it) }
        )
    }

    if (viewAccounts) {
        AccountsListScreen(
            header = header,
            accounts = tab.accounts,
            closedAccounts = tab.closed,
            isClosedExpanded = isClosedExpanded,
            onClosedToggle = { isClosedExpanded = !isClosedExpanded },
            onClick = {
                viewModel.setAccountId(it.id)
                onAccountClick(it.id)
            },
            onLongClick = { selectedAccount.value = it },
            openAccountId = openAccountId,
            actions = accountActions
        )
    } else {
        val groups by groupsViewModel.accountGroups.collectAsState()

        var group2Delete by remember { mutableStateOf<AccountGroupUiModel?>(null) }
        if (group2Delete != null) {
            AlertDialog(
                title = { Text(stringResource(Res.string.account_group_delete_title)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.account_group_delete_message,
                            group2Delete!!.name
                        )
                    )
                },
                onDismissRequest = { group2Delete = null },
                dismissButton = {
                    TextButton(onClick = { group2Delete = null }) {
                        Text(stringResource(Res.string.dialog_cancel))
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        groupsViewModel.deleteGroup(group2Delete!!.id)
                        group2Delete = null
                    }) {
                        Text(stringResource(Res.string.account_group_delete_button_yes))
                    }
                }
            )
        }

        AccountGroupsContentScreen(
            header = header,
            groups = groups,
            isExpanded = { it.toString() !in collapsedGroups },
            onToggle = {
                val id = it.toString()
                collapsedGroups = if (id in collapsedGroups) collapsedGroups - id else collapsedGroups + id
            },
            onEditClick = onAccountGroupEdit,
            onDeleteClick = { group2Delete = it },
            onAccountClick = {
                viewModel.setAccountId(it.id)
                onAccountClick(it.id)
            },
            onAccountLongClick = { selectedAccount.value = it },
            openAccountId = openAccountId,
            actions = accountActions
        )
    }
}
