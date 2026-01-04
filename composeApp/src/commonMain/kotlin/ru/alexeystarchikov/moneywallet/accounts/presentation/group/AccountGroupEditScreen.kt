package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_create_title
import moneywallet.composeapp.generated.resources.account_group_edit_cancel_changes
import moneywallet.composeapp.generated.resources.account_group_edit_confirm_cancel
import moneywallet.composeapp.generated.resources.account_group_edit_has_changed
import moneywallet.composeapp.generated.resources.account_group_edit_title
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.baseline_save_24
import moneywallet.composeapp.generated.resources.dialog_no
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.AccountGroupSaveErrorSnack
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.toImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountGroupEditScreen(
    viewModel: AccountGroupEditViewModel,
    onGoBack: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    var askToGoBack by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (askToGoBack) {
        AlertDialog(
            onDismissRequest = { askToGoBack = false },
            title = { Text(stringResource(Res.string.account_group_edit_has_changed)) },
            text = { Text(stringResource(Res.string.account_group_edit_cancel_changes)) },
            confirmButton = {
                TextButton(onClick = {
                    askToGoBack = false
                    viewModel.discardChanges()
                    coroutineScope.launch {
                        delay(100)
                        onGoBack()
                    }
                }) {
                    Text(stringResource(Res.string.account_group_edit_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = { askToGoBack = false }) {
                    Text(stringResource(Res.string.dialog_no))
                }
            }
        )
    }

    val changedState = viewModel.changed.collectAsState()
    AccountGroupEditBackHandler(changedState) {
        askToGoBack = true
    }

    var showReorderDialog by remember { mutableStateOf(false) }
    if (showReorderDialog) {
        val accounts by viewModel.accounts.collectAsState()
        val reorderItems = remember { accounts.map { it.id to it.name }.toImmutableList() }
        ReorderItemsDialog(
            items = reorderItems,
            onDismiss = { showReorderDialog = false },
            onConfirm = {
                showReorderDialog = false
                viewModel.applyOrder(it)
            }
        )
    }

    Scaffold(
        modifier = Modifier.imePadding() // for iOS
        ,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewAccount by viewModel.isNewGroup.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        text = stringResource(
                            if (isNewAccount)
                                Res.string.account_group_create_title
                            else
                                Res.string.account_group_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewModel.changed.value)
                            askToGoBack = true
                        else
                            onGoBack()
                    }) {
                        Icon(
                            painterResource(Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        showReorderDialog = true
                    }) {
                        Icon(painterResource(Res.drawable.baseline_reorder_24), null)
                    }
                }
            )
        },
        floatingActionButton = {
            AccountGroupSaveErrorSnack(viewModel.errors)

            FloatingActionButton(onClick = {
                viewModel.save {
                    onGoBack()
                }
            }) {
                Icon(painterResource(Res.drawable.baseline_save_24), null)
            }
        }
    ) { contentPadding ->
        var showAddAccount by remember { mutableStateOf(false) }
        val availableAccounts by viewModel.availableAccounts.collectAsState()

        if (showAddAccount) {
            AccountSelectDialog(
                accounts = availableAccounts,
                onSelect = {
                    viewModel.addAccount(it.id)
                    showAddAccount = false
                },
                onDismiss = { showAddAccount = false }
            )
        }

        val name by viewModel.name.collectAsState()
        val accounts by viewModel.accounts.collectAsState()

        AccountGroupEditContent(
            modifier = Modifier.padding(contentPadding),
            name = name,
            onNameChange = viewModel::setName,
            accounts = accounts,
            onAddAccount = { showAddAccount = true },
            onDeleteAccount = { viewModel.deleteAccount(it.id) }
        )
    }
}
