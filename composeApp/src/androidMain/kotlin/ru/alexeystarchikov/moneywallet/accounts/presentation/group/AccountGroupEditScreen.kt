package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalUuidApi::class)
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
            title = { Text(stringResource(id = R.string.account_group_edit_has_changed)) },
            text = { Text(stringResource(id = R.string.account_group_edit_cancel_changes)) },
            confirmButton = {
                TextButton(onClick = {
                    askToGoBack = false
                    viewModel.discardChanges()
                    coroutineScope.launch {
                        delay(100)
                        onGoBack()
                    }
                }) {
                    Text(stringResource(id = R.string.account_group_edit_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = { askToGoBack = false }) {
                    Text(stringResource(id = R.string.dialog_no))
                }
            }
        )
    }

    AccountGroupEditBackHandler(viewModel) {
        askToGoBack = true
    }

    var showReorderDialog by remember { mutableStateOf(false) }
    if (showReorderDialog) {
        val accounts by viewModel.accounts.collectAsState()
        ReorderItemsDialog(
            items = accounts.map { it.id to it.name },
            onDismiss = { showReorderDialog = false },
            onConfirm = {
                showReorderDialog = false
                viewModel.applyOrder(it)
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewAccount by viewModel.isNewGroup.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = if (isNewAccount) R.string.account_group_create_title else R.string.account_group_edit_title)) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewModel.changed)
                            askToGoBack = true
                        else
                            onGoBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        showReorderDialog = true
                    }) {
                        Icon(Icons.Default.Reorder, null)
                    }
                }
            )
        },
        floatingActionButton = {
            val localContext = LocalContext.current

            FloatingActionButton(onClick = {
                if (viewModel.name.value.isEmpty()) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(localContext.getString(R.string.account_group_edit_name_empty_error))
                    }
                } else {
                    viewModel.save()
                    coroutineScope.launch {
                        delay(100)
                        onGoBack()
                    }
                }
            }) {
                Icon(Icons.Default.Save, null)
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
