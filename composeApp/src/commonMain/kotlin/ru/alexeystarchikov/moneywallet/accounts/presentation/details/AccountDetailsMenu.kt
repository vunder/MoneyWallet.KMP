package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_interest_setup
import moneywallet.composeapp.generated.resources.account_details_match_balance
import moneywallet.projection.generated.resources.projection
import moneywallet.composeapp.generated.resources.account_details_show_details
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText

@Composable
fun AccountDetailsMenu(
    hasProjection: Boolean,
    hasInterest: Boolean,
    onMatchBalance: () -> Unit,
    onProjection: () -> Unit,
    onSetupInterest: () -> Unit,
    onEdit: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    IconButton(onClick = { menuExpanded = true }) {
        Icon(painterResource(Res.drawable.baseline_more_vert_24), null)
    }
    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false }
    ) {
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.account_details_match_balance)) },
            onClick = {
                menuExpanded = false
                onMatchBalance()
            }
        )
        if (hasProjection) {
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(moneywallet.projection.generated.resources.Res.string.projection)) },
                onClick = {
                    menuExpanded = false
                    onProjection()
                }
            )
        }
        if (hasInterest) {
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(Res.string.account_details_interest_setup)) },
                onClick = {
                    menuExpanded = false
                    onSetupInterest()
                }
            )
        }
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.budget_edit)) },
            onClick = {
                menuExpanded = false
                onEdit()
            }
        )
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.account_details_show_details)) },
            onClick = {
                menuExpanded = false
                onDetails()
            }
        )
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.budget_delete)) },
            onClick = {
                menuExpanded = false
                onDelete()
            }
        )
    }
}
