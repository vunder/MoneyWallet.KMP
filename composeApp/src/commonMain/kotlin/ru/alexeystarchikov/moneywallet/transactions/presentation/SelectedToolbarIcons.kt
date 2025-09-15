package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.ic_confirmed_black_24dp
import moneywallet.composeapp.generated.resources.transaction_confirm
import moneywallet.composeapp.generated.resources.transaction_duplicate
import moneywallet.composeapp.generated.resources.transaction_schedule
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection

@Composable
fun RowScope.SelectedToolbarIcons(
    transactionOperations: TransactionOperations,
    singleSelection: Boolean,
    onAction: (ActionOverSelection) -> Unit
) {
    // Confirm
    if (transactionOperations.contains(TransactionOperations.Confirm))
        IconButton(onClick = { onAction(ActionOverSelection.Confirm) }) {
            DrawableResource(
                modifier = Modifier.size(InputChipDefaults.AvatarSize),
                drawableRes = Res.drawable.ic_confirmed_black_24dp,
                contentDescription = stringResource(Res.string.transaction_confirm),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    // Delete
    if (transactionOperations.contains(TransactionOperations.Delete))
        IconButton(onClick = { onAction(ActionOverSelection.Delete) }) {
            Icon(
                Icons.Default.Delete,
                stringResource(Res.string.budget_delete)
            )
        }
    if (singleSelection) {
        // Duplicate
        if (transactionOperations.contains(TransactionOperations.Duplicate))
            IconButton(onClick = { onAction(ActionOverSelection.Duplicate) }) {
                Icon(
                    Icons.Default.ContentCopy,
                    stringResource(Res.string.transaction_duplicate)
                )
            }
        // Schedule
        if (transactionOperations.contains(TransactionOperations.Schedule))
            IconButton(onClick = { onAction(ActionOverSelection.Schedule) }) {
                Icon(
                    Icons.Default.Schedule,
                    stringResource(Res.string.transaction_schedule)
                )
            }
    }
}

@Preview
@Composable
private fun PreviewSelectedToolbarIconsSingleSelection() {
    AppTheme {
        Row {
            SelectedToolbarIcons(
                TransactionOperations(
                    (0..12).sumOf { 1 shl it }
                ),
                singleSelection = true,
                onAction = {}
            )
        }
    }
}

@Preview
@Composable
private fun PreviewSelectedToolbarIconsMultipleSelection() {
    AppTheme {
        Row {
            SelectedToolbarIcons(
                TransactionOperations(
                    (0..12).sumOf { 1 shl it }
                ),
                singleSelection = false,
                onAction = {}
            )
        }
    }
}
