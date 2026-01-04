package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.PopupProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.transaction_remove_location
import moneywallet.composeapp.generated.resources.transactions_change_category
import moneywallet.composeapp.generated.resources.transactions_change_project
import moneywallet.composeapp.generated.resources.transactions_change_receiver
import moneywallet.composeapp.generated.resources.transactions_change_tags
import moneywallet.composeapp.generated.resources.transactions_clear_project
import moneywallet.composeapp.generated.resources.transactions_clear_receiver
import moneywallet.composeapp.generated.resources.transactions_clear_tags
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection

@Composable
fun RowScope.SelectedMoreMenu(
    transactionOperations: TransactionOperations,
    onAction: (ActionOverSelection) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    IconButton(onClick = { menuExpanded = true }) {
        Icon(painterResource(Res.drawable.baseline_more_vert_24), null)
    }
    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        properties = PopupProperties(dismissOnClickOutside = true, dismissOnBackPress = true)
    ) {
        if (transactionOperations.contains(TransactionOperations.ChangeReceiver))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_change_receiver))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ChangeReceiver)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ClearReceiver))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_clear_receiver))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ClearReceiver)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ChangeCategory))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_change_category))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ChangeCategory)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ChangeProject))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_change_project))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ChangeProject)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ClearProject))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_clear_project))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ClearProject)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ChangeTags))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_change_tags))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ChangeTags)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ClearTags))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transactions_clear_tags))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.ClearTags)
                }
            )
        if (transactionOperations.contains(TransactionOperations.ClearLocation))
            DropdownMenuItem(
                text = {
                    ContextMenuText(stringResource(Res.string.transaction_remove_location))
                },
                onClick = {
                    menuExpanded = false
                    onAction(ActionOverSelection.RemoveLocationData)
                }
            )
    }
}
