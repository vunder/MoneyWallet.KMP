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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountEditActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountProjectionActivity
import ru.alexeystarchikov.moneywallet.accounts.groups.AccountGroupEditActivity
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText

@Composable
fun AccountsScreen(
    viewModel: AccountListViewModel,
    groupsViewModel: AccountGroupListViewModel,
    additionalActions: SnapshotStateMap<Int, @Composable (ColumnScope.() -> Unit)>,
    onCloseMenu: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState(initial = persistentListOf())
    var reorder by remember { mutableStateOf(false) }
    val viewAccounts by viewModel.showAccounts.collectAsState()

    additionalActions[1] = {
        val showClosedAccounts by viewModel.showClosedAccounts.collectAsState()
        if (showClosedAccounts)
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(id = R.string.account_list_show_only_open)) },
                onClick = {
                    onCloseMenu()
                    viewModel.setShowClosedAccounts(false)
                }
            )
        else
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(id = R.string.account_list_show_all)) },
                onClick = {
                    onCloseMenu()
                    viewModel.setShowClosedAccounts(true)
                }
            )
        DropdownMenuItem(
            enabled = viewAccounts,
            text = { ContextMenuText(stringResource(id = R.string.account_list_reorder)) },
            onClick = {
                onCloseMenu()
                reorder = true
            }
        )
    }

    if (reorder) {
        ReorderItemsDialog(
            items = accounts.map { it.id to it.name },
            onDismiss = { reorder = false },
            onConfirm = {
                reorder = false
                viewModel.setAccountsOrder(it)
            }
        )
    }

    val localContext = LocalContext.current
    var selectedAccount by remember { mutableStateOf<AccountUiModel?>(null) }
    var account2Delete by remember { mutableStateOf<AccountUiModel?>(null) }
    var accountDetails by remember { mutableStateOf<AccountUiModel?>(null) }
    if (selectedAccount != null) {
        AccountMenuBottomSheet(
            item = selectedAccount!!,
            onDismiss = { selectedAccount = null },
            onProjectionClick = {
                localContext.startActivity(
                    AccountProjectionActivity.newIntent(
                        localContext,
                        selectedAccount!!.id
                    )
                )
                selectedAccount = null
            },
            onEditClick = {
                localContext.startActivity(
                    AccountEditActivity.newIntent(
                        localContext,
                        selectedAccount!!.id,
                        selectedAccount!!.type
                    )
                )
                selectedAccount = null
            },
            onDeleteClick = {
                account2Delete = selectedAccount
                selectedAccount = null
            },
            onDetailsClick = {
                accountDetails = selectedAccount
                selectedAccount = null
            }
        )
    }
    if (account2Delete != null) {
        DeleteAccountDialog(
            accountName = account2Delete!!.name,
            onDismiss = { account2Delete = null },
            onConfirm = {
                viewModel.deleteAccount(account2Delete!!.id, localContext)
                account2Delete = null
            }
        )
    }
    if (accountDetails != null) {
        AccountDetailsBottomSheet(
            item = accountDetails!!,
            onDismiss = { accountDetails = null }
        )
    }

    if (viewAccounts) {
        AccountsListScreen(
            accounts = accounts,
            onClick = {
                viewModel.setAccountId(it.id)
                val intent = AccountDetailsActivity.newIntent(localContext, it.id, it.type)
                localContext.startActivity(intent)
            },
            onLongClick = { selectedAccount = it }
        )
    } else {
        val groups by groupsViewModel.accountGroupsCached.collectAsState()

        var group2Delete by remember { mutableStateOf<AccountGroupUiModel?>(null) }
        if (group2Delete != null) {
            AlertDialog(
                title = { Text(stringResource(id = R.string.account_group_delete_title)) },
                text = {
                    Text(
                        stringResource(
                            id = R.string.account_group_delete_message,
                            group2Delete!!.name
                        )
                    )
                },
                onDismissRequest = { group2Delete = null },
                dismissButton = {
                    TextButton(onClick = { group2Delete = null }) {
                        Text(stringResource(id = R.string.dialog_cancel))
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        groupsViewModel.deleteGroup(group2Delete!!.id)
                        group2Delete = null
                    }) {
                        Text(stringResource(id = R.string.account_group_delete_button_yes))
                    }
                }
            )
        }

        AccountGroupsContentScreen(
            groups = groups,
            onEditClick = {
                val accountGroupEditIntent =
                    AccountGroupEditActivity.newIntent(localContext, it)
                localContext.startActivity(accountGroupEditIntent)
//                        val activityOptions = ActivityOptionsCompat.makeSceneTransitionAnimation(
//                            requireActivity(),
//                            androidx.core.util.Pair(
//                                view.findViewById(R.id.accounts_group_title),
//                                "group_name"
//                            ),
////            androidx.core.util.Pair(view.findViewById(R.id.accounts_group_title), "accounts"),
//                        )
//                        requireContext().startActivity(accountGroupEditIntent, activityOptions.toBundle())
            },
            onDeleteClick = { group2Delete = it },
            onAccountClick = {
                viewModel.setAccountId(it.id)
                val intent = AccountDetailsActivity.newIntent(localContext, it.id, it.type)
                localContext.startActivity(intent)
            },
            onAccountLongClick = { selectedAccount = it }
        )
    }
}
