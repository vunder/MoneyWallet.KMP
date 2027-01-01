package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_create_title
import moneywallet.composeapp.generated.resources.account_group_edit_has_changed
import moneywallet.composeapp.generated.resources.account_group_edit_title
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.baseline_save_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.AppSnackbarHost
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.AccountGroupSaveErrorSnack
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.UnsavedChangesGuard
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.UnsavedChangesHandler
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.toAccountPickerItems
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerDialog
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun AccountGroupEditScreen(
    viewModel: AccountGroupEditViewModel,
    unsavedChangesGuard: UnsavedChangesGuard,
    onGoBack: () -> Unit
) {
    UnsavedChangesHandler(
        guard = unsavedChangesGuard,
        changed = viewModel.changed.collectAsState(),
        title = Res.string.account_group_edit_has_changed,
        onDiscard = viewModel::discardChanges,
        onGoBack = onGoBack
    )

    val isDeleted by viewModel.isDeleted.collectAsState()
    LaunchedEffect(isDeleted) {
        if (isDeleted)
            onGoBack()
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
        snackbarHost = { AppSnackbarHost() },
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
                    BackNavigationButton(onClick = { unsavedChangesGuard.runOrAsk(onGoBack) })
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
            AccountPickerDialog(
                accounts = remember(availableAccounts) { availableAccounts.toAccountPickerItems() },
                onSelect = {
                    viewModel.addAccount(it)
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
