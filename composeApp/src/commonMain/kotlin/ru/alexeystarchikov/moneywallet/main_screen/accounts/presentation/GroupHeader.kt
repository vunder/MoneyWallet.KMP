package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_actions
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

/** Name, total and ⋮ menu of an accounts group. [isCompact]: the total is under the name. */
@Composable
fun GroupHeader(
    name: String,
    balance: String,
    isExpanded: Boolean,
    hasAccounts: Boolean,
    onToggle: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val total = @Composable {
        Text(
            text = balance,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
    CollapsibleCardHeader(
        modifier = modifier,
        title = name,
        isExpanded = isExpanded,
        hasRows = hasAccounts,
        onToggle = onToggle,
        subtitle = { if (isCompact) total() }
    ) {
        if (!isCompact) total()
        GroupMenu(onEditClick, onDeleteClick)
    }
}

@Composable
private fun GroupMenu(onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isMenuOpen = true }) {
            Icon(
                painterResource(Res.drawable.baseline_more_vert_24),
                contentDescription = stringResource(Res.string.account_group_actions)
            )
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(Res.string.budget_edit)) },
                onClick = {
                    isMenuOpen = false
                    onEditClick()
                }
            )
            DropdownMenuItem(
                text = { ContextMenuText(stringResource(Res.string.budget_delete)) },
                onClick = {
                    isMenuOpen = false
                    onDeleteClick()
                }
            )
        }
    }
}

@Preview
@Composable
private fun PreviewGroupHeader() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        GroupHeader(
            name = "Some group",
            balance = "$123 456.789",
            isExpanded = false,
            hasAccounts = true,
            onToggle = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}
